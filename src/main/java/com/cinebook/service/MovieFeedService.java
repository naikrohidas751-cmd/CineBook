package com.cinebook.service;

import com.cinebook.*;
import com.cinebook.repository.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class MovieFeedService {
    private static final Logger log = LoggerFactory.getLogger(MovieFeedService.class);
    private static final String API = "https://api.themoviedb.org/3";
    private static final String IMAGE = "https://image.tmdb.org/t/p/";
    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final Duration FRESH_FOR = Duration.ofHours(24);
    private static final Map<Integer, String> GENRES = Map.ofEntries(
            Map.entry(28, "Action"), Map.entry(12, "Adventure"), Map.entry(16, "Animation"),
            Map.entry(35, "Comedy"), Map.entry(80, "Crime"), Map.entry(18, "Drama"),
            Map.entry(14, "Fantasy"), Map.entry(27, "Horror"), Map.entry(9648, "Mystery"),
            Map.entry(10749, "Romance"), Map.entry(878, "Sci-Fi"), Map.entry(53, "Thriller"),
            Map.entry(10752, "War"), Map.entry(10751, "Family"), Map.entry(36, "History"),
            Map.entry(10402, "Music"), Map.entry(99, "Documentary"), Map.entry(37, "Western"),
            Map.entry(10770, "TV Movie"), Map.entry(10769, "Foreign"));

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final CatalogUpdateBroadcaster catalogUpdateBroadcaster;
    private final AtomicBoolean refreshing = new AtomicBoolean();
    private volatile List<Movie> movies = List.of();
    private volatile Instant lastUpdated;
    private volatile Instant lastAttempt;
    private volatile String lastError;

    public MovieFeedService(ObjectMapper objectMapper, CatalogUpdateBroadcaster catalogUpdateBroadcaster) {
        this.objectMapper = objectMapper;
        this.catalogUpdateBroadcaster = catalogUpdateBroadcaster;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    }

    public List<Movie> movies() { return movies; }

    public boolean configured() { return !apiToken().isBlank(); }

    public FeedStatus status() {
        return new FeedStatus(configured(), lastUpdated, movies.size(), lastError);
    }

    /** Refresh at most once per day when a visitor requests the catalog. */
    public void refreshIfStale() {
        if (!configured() || (lastUpdated != null && Duration.between(lastUpdated, Instant.now()).compareTo(FRESH_FOR) < 0)) return;
        if (lastError != null && lastAttempt != null && Duration.between(lastAttempt, Instant.now()).compareTo(Duration.ofHours(6)) < 0) return;
        if (refreshing.compareAndSet(false, true)) {
            java.util.concurrent.CompletableFuture.runAsync(this::refreshClaimed);
        }
    }

    @Scheduled(cron = "0 20 5 * * *", zone = "Asia/Kolkata")
    public void refreshDaily() {
        if (configured()) refresh();
    }

    private void refresh() {
        if (!refreshing.compareAndSet(false, true)) return;
        refreshClaimed();
    }

    private void refreshClaimed() {
        lastAttempt = Instant.now();
        try {
            List<Movie> updated = new ArrayList<>();
            updated.addAll(fetchList("/movie/now_playing?language=en-IN&region=IN&page=1", "Now showing · TMDB"));
            updated.addAll(fetchList("/movie/upcoming?language=en-IN&region=IN&page=1", "Upcoming · TMDB"));
            updated.addAll(fetchList("/trending/movie/day?language=en-IN&page=1", "Trending · TMDB"));
            Map<String, Movie> unique = new LinkedHashMap<>();
            for (Movie movie : updated) unique.putIfAbsent(movie.id(), movie);
            movies = List.copyOf(unique.values());
            lastUpdated = Instant.now();
            lastError = null;
            catalogUpdateBroadcaster.publish(lastUpdated, movies.size());
            log.info("Updated daily India movie feed from TMDB: {} titles", movies.size());
        } catch (Exception error) {
            lastError = error.getMessage() == null ? "Movie feed could not be refreshed." : "Movie feed could not be refreshed. Check the API token and network connection.";
            log.warn("TMDB daily movie refresh failed: {}", error.getClass().getSimpleName());
        } finally {
            refreshing.set(false);
        }
    }

    private List<Movie> fetchList(String path, String releaseLabel) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(API + path))
                .timeout(Duration.ofSeconds(7))
                .header("Authorization", "Bearer " + apiToken())
                .header("Accept", "application/json")
                .GET().build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("TMDB returned HTTP " + response.statusCode());
        }
        JsonNode results = objectMapper.readTree(response.body()).path("results");
        List<Movie> found = new ArrayList<>();
        if (!results.isArray()) return found;
        for (JsonNode item : results) {
            if (item.path("adult").asBoolean(false)) continue;
            long tmdbId = item.path("id").asLong(0);
            String title = item.path("title").asText(item.path("original_title").asText(""));
            if (tmdbId == 0 || title.isBlank()) continue;
            String releaseDate = item.path("release_date").asText("");
            String displayStatus = releaseLabel;
            if (releaseLabel.startsWith("Trending") && isFuture(releaseDate)) displayStatus = "Upcoming · TMDB";
            String imagePath = item.path("poster_path").asText("");
            String backdropPath = item.path("backdrop_path").asText("");
            int voteCount = item.path("vote_count").asInt(0);
            double voteAverage = item.path("vote_average").asDouble(0);
            String rating = voteCount >= 15 && voteAverage > 0
                    ? String.format(Locale.ROOT, "TMDB %.1f/10", voteAverage) : "Not rated yet";
            String voteLabel = voteCount > 0 ? "TMDB · " + voteCount + " votes" : "New listing";
            found.add(new Movie("tmdb-" + tmdbId, title,
                    genreNames(item.path("genre_ids")), 0, rating,
                    item.path("overview").asText("See the movie listing for details."),
                    imagePath.isBlank() ? "" : IMAGE + "w780" + imagePath,
                    languageName(item.path("original_language").asText("")), "2D", displayStatus,
                    voteLabel, backdropPath.isBlank() ? "" : IMAGE + "w1280" + backdropPath));
        }
        return found;
    }

    private static String apiToken() { return System.getenv().getOrDefault("TMDB_API_KEY", "").trim(); }

    private static boolean isFuture(String date) {
        try { return LocalDate.parse(date).isAfter(LocalDate.now(INDIA)); }
        catch (DateTimeParseException ignored) { return false; }
    }

    private static String genreNames(JsonNode ids) {
        if (!ids.isArray()) return "Movie";
        List<String> genres = new ArrayList<>();
        for (JsonNode id : ids) {
            String genre = GENRES.get(id.asInt());
            if (genre != null && !genres.contains(genre)) genres.add(genre);
        }
        return genres.isEmpty() ? "Movie" : String.join(" / ", genres);
    }

    private static List<String> languageName(String code) {
        return switch (code.toLowerCase(Locale.ROOT)) {
            case "en" -> List.of("English"); case "hi" -> List.of("Hindi");
            case "ta" -> List.of("Tamil"); case "kn" -> List.of("Kannada");
            case "te" -> List.of("Telugu"); case "ml" -> List.of("Malayalam");
            case "bn" -> List.of("Bengali"); case "mr" -> List.of("Marathi");
            case "gu" -> List.of("Gujarati"); case "pa" -> List.of("Punjabi");
            default -> code.isBlank() ? List.of("Multi-language") : List.of(code.toUpperCase(Locale.ROOT));
        };
    }

    public record FeedStatus(boolean configured, Instant lastUpdated, int movieCount, String lastError) { }
}
