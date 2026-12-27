package com.cinebook.service;

import com.cinebook.*;
import com.cinebook.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.scheduling.annotation.Scheduled;

import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import java.util.HashSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class CinemaCatalogService {
    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final Map<String, String> OFFICIAL_POSTERS = Map.of(
            "avengers-doomsday", "https://image.tmdb.org/t/p/w780/jzPwsojjFStf5lR5Nm07w2hH56G.jpg",
            "dune-part-three", "https://image.tmdb.org/t/p/w780/q2oFnkbhYsDKsYMMl8PyGOAPfjY.jpg",
            "hexed", "https://image.tmdb.org/t/p/w780/yykeYKbDBM9eUMJUucaaDo2mi1p.jpg",
            "wildwood", "https://image.tmdb.org/t/p/w780/snFM00mpNAfUzUtkdEW0uDEvXA0.jpg",
            "ramayana", "https://image.tmdb.org/t/p/w780/gDiqnP9G9lO3ciafEMVEjvzAXKN.jpg");
    private static final List<String> CITIES = List.of(
            "Bengaluru", "Mumbai", "Delhi NCR", "Hyderabad", "Chandigarh", "Ahmedabad", "Pune", "Chennai", "Kolkata", "Kochi",
            "Agartala", "Agra", "Aizawl", "Ajmer", "Alappuzha", "Aligarh", "Alwar", "Amaravati", "Ambala", "Amravati", "Amritsar", "Anand", "Anantapur", "Asansol", "Aurangabad (Chhatrapati Sambhajinagar)", "Ayodhya",
            "Baddi", "Bagalkot", "Bahadurgarh", "Balasore", "Ballari", "Bareilly", "Bathinda", "Belagavi", "Berhampur", "Bharuch", "Bhagalpur", "Bhavnagar", "Bhilai", "Bhilwara", "Bhiwandi", "Bhiwani", "Bhopal", "Bhubaneswar", "Bhuj", "Bidar", "Bihar Sharif", "Bijapur", "Bikaner", "Bilaspur", "Bokaro", "Burdwan",
            "Calicut", "Cannanore", "Chandrapur", "Chhatarpur", "Chittoor", "Coimbatore", "Cuddalore", "Cuttack",
            "Davanagere", "Dehradun", "Deoghar", "Dhanbad", "Dharamshala", "Dibrugarh", "Dimapur", "Durg", "Durgapur",
            "Erode", "Faridabad", "Firozabad", "Gandhinagar", "Gangtok", "Gaya", "Ghaziabad", "Gorakhpur", "Greater Noida", "Guntur", "Gurugram", "Guwahati", "Gwalior",
            "Haldwani", "Hassan", "Hisar", "Hosur", "Howrah", "Hubballi", "Imphal", "Indore", "Itanagar", "Jabalpur", "Jaipur", "Jalandhar", "Jalgaon", "Jammu", "Jamnagar", "Jamshedpur", "Jhansi", "Jodhpur", "Jorhat",
            "Kadapa", "Kakinada", "Kalaburagi", "Kanchipuram", "Kannur", "Kanpur", "Karimnagar", "Karnal", "Kasaragod", "Khammam", "Kharagpur", "Kolhapur", "Kollam", "Kota", "Kottayam", "Kozhikode", "Kumbakonam", "Kurnool",
            "Latur", "Leh", "Ludhiana", "Lucknow", "Madurai", "Malappuram", "Mangaluru", "Mathura", "Meerut", "Moradabad", "Motihari", "Mysuru",
            "Nagercoil", "Nagpur", "Nanded", "Nashik", "Navi Mumbai", "Nellore", "Noida", "Ongole",
            "Palakkad", "Panaji", "Panipat", "Patiala", "Patna", "Pondicherry", "Prayagraj", "Puducherry", "Puri", "Purnia",
            "Raipur", "Rajahmundry", "Rajkot", "Ranchi", "Ratlam", "Rewa", "Rishikesh", "Rohtak", "Rourkela",
            "Sagar", "Salem", "Sangli", "Satara", "Satna", "Shillong", "Shimla", "Siliguri", "Silvassa", "Sindhudurg", "Solapur", "Sonipat", "Srinagar", "Surat",
            "Thane", "Thanjavur", "Thiruvananthapuram", "Thrissur", "Tiruchirappalli", "Tirunelveli", "Tirupati", "Tiruppur", "Tumakuru", "Udaipur", "Udupi", "Ujjain", "Vadodara", "Valsad", "Varanasi", "Vapi", "Vasco da Gama", "Vellore", "Vijayawada", "Visakhapatnam", "Warangal", "Yamunanagar"
    );
    private static final List<String> ROWS = List.of("A", "B", "C", "D", "E", "F", "G", "H", "J");
    private final List<Movie> movies = List.of(
            new Movie("avengers-doomsday", "Avengers: Doomsday", "Action / Adventure / Fantasy / Sci-Fi", 155, "UA 16+",
                    "Three beloved heroes from distinct universes are pulled onto a collision course with an existential threat.",
                    OFFICIAL_POSTERS.get("avengers-doomsday"),
                    List.of("English", "Hindi", "Tamil", "Telugu"), "2D · IMAX", "Releasing 17 Dec", "1.4M+ interested"),
            new Movie("dune-part-three", "Dune: Part Three", "Action / Adventure / Drama / Sci-Fi", 150, "UA 16+",
                    "Paul Atreides faces the consequences of his reign as old allies return and new threats emerge.",
                    OFFICIAL_POSTERS.get("dune-part-three"),
                    List.of("English", "Hindi"), "2D · IMAX", "Releasing 18 Dec", "150K+ interested"),
            new Movie("hexed", "Hexed", "Adventure / Animation / Comedy / Fantasy", 103, "UA 13+",
                    "An awkward teenager discovers their quirks may be magical and gets swept into a secret world.",
                    OFFICIAL_POSTERS.get("hexed"),
                    List.of("English", "Hindi"), "2D · 4DX", "In cinemas", "9/10 audience rating"),
            new Movie("wildwood", "Wildwood", "Animation / Adventure / Fantasy", 110, "UA 13+",
                    "A girl enters a mysterious forest on a quest to save her baby brother.",
                    OFFICIAL_POSTERS.get("wildwood"),
                    List.of("English", "Hindi"), "2D", "In cinemas", "Audience favourite"),
            new Movie("ramayana", "Ramayana", "Action / Adventure / Drama", 175, "U",
                    "An epic retelling of the timeless story of Rama, Sita, and the journey that binds them.",
                    OFFICIAL_POSTERS.get("ramayana"), List.of("Hindi", "Kannada", "Telugu", "Tamil", "Malayalam"), "2D · IMAX", "In cinemas", "Now showing"),
            new Movie("eetha", "Eetha", "Drama / Musical", 142, "UA 16+",
                    "A stirring musical drama about ambition, family, and finding a voice of your own.",
                    "", List.of("Kannada", "Hindi"), "2D", "In cinemas", "Now showing"),
            listedMovie("vrushakarma", "Vrushakarma", "Adventure / Fantasy / Thriller", "Telugu,Hindi,Tamil,Kannada,Malayalam", false),
            listedMovie("maatrubhumi", "MaatruBhumi: May War Rest in Peace", "Action / Drama / War", "Hindi", false),
            listedMovie("mayan-beyond-the-shadows", "Mayan - Beyond The Shadows", "Horror / Mystery / Thriller", "Malayalam", false),
            listedMovie("alias-rukmini", "Alias Rukmini", "Drama / Thriller", "Telugu", false),
            listedMovie("train", "Train", "Action / Thriller", "Tamil", false),
            listedMovie("lakshmiputhra", "Lakshmiputhra", "Drama / Family", "Kannada", false),
            listedMovie("aot-aakasamlo-oka-tara", "AOT - Aakasamlo Oka Tara", "Drama / Romance", "Telugu,Tamil,Malayalam", false),
            listedMovie("makkal-kaavalan", "Makkal Kaavalan", "Action / Drama", "Tamil", false),
            listedMovie("mr-jack", "MR JACK", "Comedy / Drama", "Kannada", false),
            listedMovie("marriage-party", "Marriage Party", "Comedy / Family / Romance", "Kannada", false),
            listedMovie("yeh-prem-mol-liya", "Yeh Prem Mol Liya", "Drama / Romance", "Hindi", false),
            listedMovie("violent-night-2", "Violent Night 2", "Action / Comedy", "English", false),
            listedMovie("devi-mahathme", "Devi Mahathme", "Drama / Family", "Kannada", false),
            listedMovie("hello-kadhal", "Hello Kadhal", "Comedy / Romance", "Tamil", false),
            listedMovie("hail-mary", "Hail Mary", "Drama / Thriller", "Malayalam", false),
            listedMovie("hubballi-hunters", "Hubballi Hunters", "Comedy / Supernatural", "Kannada", false),
            listedMovie("jaga-mecchida-maga", "Jaga Mecchida Maga", "Drama / Family", "Kannada", false),
            listedMovie("dune-part-two", "Dune: Part Two", "Action / Adventure / Sci-Fi", "English,Hindi", false),
            listedMovie("dune", "Dune", "Action / Adventure / Sci-Fi", "English,Hindi", false),
            listedMovie("annamalai", "Annamalai", "Action / Drama", "Tamil", false),
            listedMovie("you-can-see-everything", "You Can See Everything", "Drama", "English", false),
            listedMovie("pabbar", "Pabbar", "Crime / Thriller", "Kannada", false),
            listedMovie("godzilla-minus-zero", "Godzilla Minus Zero", "Action / Sci-Fi", "Japanese,English", false),
            listedMovie("sadhak-bamakhyapa", "Sadhak Bamakhyapa", "Biography / Drama", "Bengali", false),
            listedMovie("shankarabharanna", "Shankarabharanna", "Drama / Family", "Kannada", false),
            listedMovie("premada-oorali", "Premada Oorali", "Drama / Romance", "Kannada", false),
            listedMovie("nam-gani-b-com-pass-2", "Nam Gani B Com Pass 2", "Comedy / Drama", "Kannada", false),
            listedMovie("love-cocktail", "Love Cocktail", "Comedy / Romance", "Kannada", false),
            listedMovie("brindavihari", "Brindavihari", "Drama / Romance", "Kannada", false),
            listedMovie("ene-repeat", "ENE Repeat", "Drama / Comedy", "Telugu", false),
            listedMovie("om-operation-mole", "O.M Operation Mole", "Action / Thriller", "Tamil,Telugu,Hindi", false),
            listedMovie("hunger-games-sunrise", "The Hunger Games: Sunrise on the Reaping", "Action / Adventure / Sci-Fi", "English", false),
            listedMovie("gunmaaster-g9", "Gunmaaster G9", "Action / Thriller", "Hindi", false),
            listedMovie("bokshi", "Bokshi", "Horror / Thriller", "English", false),
            listedMovie("jailer-2", "Jailer 2", "Action / Drama", "Tamil,Telugu,Kannada", false),
            listedMovie("many-many-happy-returns", "Many Many Happy Returns", "Comedy / Drama", "Malayalam", false),
            listedMovie("cosmic-samson", "Cosmic Samson", "Drama / Fantasy", "Malayalam", false),
            listedMovie("i-play-rocky", "I Play Rocky", "Biography / Drama", "English", false),
            listedMovie("pyre", "Pyre", "Drama", "Hindi", false),
            listedMovie("pizza-boys", "Pizza Boys", "Comedy", "Tamil", false),
            listedMovie("arivu", "Arivu", "Drama", "Tamil", false),
            listedMovie("idupu-kayitham", "Idupu Kayitham", "Comedy / Drama", "Telugu", true),
            listedMovie("premante-idera", "Premante Idera", "Romance / Drama", "Telugu", false),
            listedMovie("above-the-below", "Above the Below", "Drama / Thriller", "English", false),
            listedMovie("maitri", "Maitri", "Drama", "Tamil", false),
            listedMovie("udta-teer", "Udta Teer", "Comedy / Drama", "Hindi", false),
            listedMovie("gentleman-tamil", "Gentleman (Tamil)", "Action / Thriller", "Tamil", false),
            listedMovie("sankarabharanam", "Sankarabharanam", "Drama / Musical", "Tamil,Malayalam", false),
            listedMovie("sivaji-the-boss", "Sivaji-The Boss", "Action / Drama", "Tamil,Telugu,Hindi", false),
            listedMovie("thevar", "Thevar", "Drama / Action", "Malayalam", false),
            listedMovie("pinnale", "Pinnale", "Mystery / Thriller", "Malayalam", true),
            listedMovie("kalyani", "Kalyani", "Drama / Mystery", "Malayalam", true),
            listedMovie("pyaade", "Pyaade", "Crime / Thriller", "Hindi", true),
            listedMovie("metro-lover", "Metro Lover", "Drama / Romance", "Telugu", true),
            listedMovie("bhootham-praytham", "Bhootham Praytham", "Comedy / Horror", "Malayalam", true),
            listedMovie("vallabha", "Vallabha", "Drama / Thriller", "Telugu", true),
            listedMovie("rayavalasa", "Rayavalasa", "Action / Drama", "Telugu", true),
            listedMovie("vadamanjuviratu", "Vadamanjuviratu", "Action / Drama", "Tamil", true),
            listedMovie("family-boy", "Family Boy", "Comedy / Drama", "Kannada", true),
            listedMovie("nova", "Nova", "Fantasy / Horror / Sci-Fi", "English", true),
            listedMovie("the-breaking-news", "The Breaking News", "Drama / Thriller", "Hindi", true),
            listedMovie("606", "606", "Fantasy / Mystery / Thriller", "English", true),
            listedMovie("saintali", "Saintali", "Drama / Period", "Punjabi", true),
            listedMovie("arikomban", "Arikomban", "Action / Drama", "Malayalam", true),
            listedMovie("club-kid", "Club Kid", "Comedy / Drama", "English", true),
            listedMovie("main-na-raha-mera", "Main Na Raha Mera", "Drama / Musical / Romance", "Hindi", true)
    );

    private static Movie listedMovie(String id, String title, String genre, String languageCsv, boolean upcoming) {
        List<String> languages = List.of(languageCsv.split(","));
        return new Movie(id, title, genre, 0, "See listing", "Browse the listing and sample showtimes for " + title + ".",
                "", languages, "2D", upcoming ? "Upcoming · date varies by city" : "Current listing · date varies by city",
                upcoming ? "Upcoming" : "Now listed");
    }
    private final Map<String, Showtime> showCatalog = new ConcurrentHashMap<>();
    private final JdbcTemplate jdbc;
    private final MovieFeedService movieFeed;
    private final SeatHoldService seatHoldService;

    public CinemaCatalogService(JdbcTemplate jdbc, MovieFeedService movieFeed, SeatHoldService seatHoldService) {
        this.jdbc = jdbc;
        this.movieFeed = movieFeed;
        this.seatHoldService = seatHoldService;
    }

    public List<String> cities() { return CITIES; }
    public List<Movie> movies(String city) { validateCity(city); movieFeed.refreshIfStale(); return allMovies(); }
    public List<Theatre> theatres(String city) {
        validateCity(city);
        List<Theatre> managed = jdbc.query("SELECT id,name,city,address FROM cinema_theatres WHERE active=TRUE AND city=? ORDER BY name",
                (rs, row) -> new Theatre(rs.getString("id"), rs.getString("name"), rs.getString("city"), rs.getString("address")), city);
        if (!managed.isEmpty()) return managed;
        List<String> names = cinemas(city);
        List<Theatre> preview = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            String full = names.get(i);
            int delimiter = full.indexOf(" · ");
            String name = delimiter < 0 ? full : full.substring(0, delimiter);
            String address = delimiter < 0 ? city : full.substring(delimiter + 3);
            preview.add(new Theatre("preview-" + citySlug(city) + "-" + i, name, city, address));
        }
        return List.copyOf(preview);
    }
    public Theatre theatre(String id) {
        var rows = jdbc.query("SELECT id,name,city,address FROM cinema_theatres WHERE id=? AND active=TRUE",
                (rs, row) -> new Theatre(rs.getString("id"), rs.getString("name"), rs.getString("city"), rs.getString("address")), id);
        if (!rows.isEmpty()) return rows.getFirst();
        for (String city : CITIES) for (Theatre theatre : theatres(city)) if (theatre.id().equals(id)) return theatre;
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Theatre not found.");
    }
    public List<CinemaScreen> screensForTheatre(String theatreId) {
        theatre(theatreId);
        return jdbc.query("SELECT id,theatre_id,name,seat_count,formats FROM cinema_screens WHERE theatre_id=? AND active=TRUE ORDER BY name",
                (rs, row) -> new CinemaScreen(rs.getString("id"), rs.getString("theatre_id"), rs.getString("name"), rs.getInt("seat_count"), rs.getString("formats")), theatreId);
    }
    private List<Movie> allMovies() {
        Map<String, Movie> catalog = new LinkedHashMap<>();
        movies.forEach(movie -> catalog.putIfAbsent(titleKey(movie.title()), movie));
        movieFeed.movies().forEach(movie -> catalog.put(titleKey(movie.title()), movie));
        jdbc.query("SELECT * FROM catalog_movies WHERE active=TRUE ORDER BY title", rs -> {
            String languages = rs.getString("languages_csv");
            Movie movie = new Movie(rs.getString("id"), rs.getString("title"), rs.getString("genre"),
                    rs.getInt("runtime_minutes"), rs.getString("rating"), rs.getString("synopsis"),
                    rs.getString("poster"), languages == null || languages.isBlank() ? List.of("Multi-language") : List.of(languages.split(",")),
                    rs.getString("format"), rs.getString("release_label"), rs.getString("interest"), rs.getString("backdrop"));
            catalog.put(titleKey(movie.title()), movie);
        });
        return catalog.values().stream().map(CinemaCatalogService::withOfficialPoster).toList();
    }
    private static Movie withOfficialPoster(Movie movie) {
        String poster = OFFICIAL_POSTERS.get(movie.id());
        if (poster == null || poster.equals(movie.poster())) return movie;
        return new Movie(movie.id(), movie.title(), movie.genre(), movie.runtimeMinutes(), movie.rating(),
                movie.synopsis(), poster, movie.languages(), movie.format(), movie.releaseLabel(),
                movie.interest(), movie.backdrop());
    }
    private static String titleKey(String title) { return title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", ""); }
    public Movie movie(String id) { return allMovies().stream().filter(m -> m.id().equals(id)).findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Movie not found.")); }

    public List<Showtime> shows(String movieId, String city, LocalDate date) {
        movie(movieId); validateCity(city);
        LocalDate selectedDate = date == null ? LocalDate.now(INDIA) : date;
        if (selectedDate.isBefore(LocalDate.now(INDIA)) || selectedDate.isAfter(LocalDate.now(INDIA).plusDays(6))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a date within the next 7 days.");
        }
        List<Showtime> managed = jdbc.query("SELECT sh.id,sh.show_date,sh.show_time,sh.format,sh.base_price,t.name AS theatre_name,t.city,t.address " +
                        "FROM cinema_shows sh JOIN cinema_screens sc ON sc.id=sh.screen_id " +
                        "JOIN cinema_theatres t ON t.id=sc.theatre_id " +
                        "WHERE sh.movie_id=? AND t.city=? AND sh.show_date=? AND sh.active=TRUE AND sc.active=TRUE AND t.active=TRUE " +
                        "ORDER BY sh.show_time",
                (rs, row) -> {
                    String address = rs.getString("address");
                    String label = rs.getString("theatre_name") + " · " + rs.getString("city");
                    return new Showtime(rs.getString("id"), label, address, rs.getString("format"),
                            rs.getDate("show_date").toLocalDate(), rs.getString("show_time"),
                            rs.getBigDecimal("base_price"), "Available");
                }, movieId, city, selectedDate);
        if (!managed.isEmpty()) {
            managed.forEach(show -> showCatalog.put(show.id(), show));
            return managed;
        }
        List<String> cinemas = cinemas(city);
        String[][] timeSlots = {{"10:15 AM", "1:30 PM", "4:45 PM", "8:00 PM"},
                {"9:40 AM", "12:50 PM", "4:00 PM", "7:20 PM"}, {"11:00 AM", "2:15 PM", "5:30 PM", "9:10 PM"}};
        List<Showtime> result = new ArrayList<>();
        int movieIndex = Math.max(0, movies(city).indexOf(movie(movieId)));
        for (int i = 0; i < cinemas.size(); i++) {
            String cinema = cinemas.get(i);
            for (int slot = 0; slot < 4; slot++) {
                String id = movieId + "-" + citySlug(city) + "-" + selectedDate.format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + i + "-" + slot;
                BigDecimal price = BigDecimal.valueOf(180 + (movieIndex * 20) + (i * 30) + (slot > 1 ? 30 : 0));
                String format = slot == 3 && i == 0 ? "IMAX 2D" : slot == 2 ? "Dolby Atmos 2D" : "2D";
                String status = slot == 3 ? "Filling fast" : "Available";
                Showtime show = new Showtime(id, cinema, areaOf(cinema), format, selectedDate,
                        timeSlots[(i + movieIndex) % timeSlots.length][slot], price, status);
                showCatalog.put(id, show);
                result.add(show);
            }
        }
        return result;
    }

    public List<Seat> seats(String showtimeId) {
        Showtime show = findShow(showtimeId);
        int seatLimit = seatCountForShow(showtimeId);
        seatHoldService.expireSeatHolds();
        Set<String> heldSeats = seatHoldService.activeHeldSeats(showtimeId);
        Set<String> bookedSeats = seatHoldService.bookedSeats(showtimeId);
        List<Seat> result = new ArrayList<>();
        for (int sequence = 0; sequence < seatLimit; sequence++) {
            int rowIndex = sequence / 12;
            int number = sequence % 12 + 1;
            String row = ROWS.get(rowIndex);
            String id = row + number;
            String category = rowIndex < 3 ? "Normal" : rowIndex < 6 ? "Silver" : "Comfort";
            BigDecimal base = show.price();
            BigDecimal price = switch (category) {
                case "Normal" -> base;
                case "Silver" -> base.add(BigDecimal.valueOf(50));
                default -> base.add(BigDecimal.valueOf(300));
            };
            boolean sold = (sequence * 7 + number * 3 + row.charAt(0)) % 19 == 0
                    || bookedSeats.contains(id);
            String status = sold ? "sold" : heldSeats.contains(id) ? "held" : "available";
            result.add(new Seat(id, row, number, category, status, price));
        }
        return result;
    }

    private int seatCountForShow(String showtimeId) {
        try {
            Integer configured = jdbc.queryForObject("SELECT sc.seat_count FROM cinema_shows sh JOIN cinema_screens sc ON sc.id=sh.screen_id WHERE sh.id=? AND sc.active=TRUE", Integer.class, showtimeId);
            return configured == null ? ROWS.size() * 12 : Math.min(Math.max(configured, 1), ROWS.size() * 12);
        } catch (org.springframework.dao.EmptyResultDataAccessException ignored) {
            return ROWS.size() * 12;
        }
    }

    public Showtime findShow(String id) {
        Showtime show = showCatalog.get(id);
        if (show == null) {
            var managed = jdbc.query("SELECT sh.id,sh.show_date,sh.show_time,sh.format,sh.base_price,t.name AS theatre_name,t.city,t.address " +
                            "FROM cinema_shows sh JOIN cinema_screens sc ON sc.id=sh.screen_id JOIN cinema_theatres t ON t.id=sc.theatre_id " +
                            "WHERE sh.id=? AND sh.active=TRUE AND sc.active=TRUE AND t.active=TRUE",
                    (rs, row) -> new Showtime(rs.getString("id"), rs.getString("theatre_name") + " · " + rs.getString("city"),
                            rs.getString("address"), rs.getString("format"), rs.getDate("show_date").toLocalDate(),
                            rs.getString("show_time"), rs.getBigDecimal("base_price"), "Available"), id);
            if (!managed.isEmpty()) { show = managed.getFirst(); showCatalog.put(id, show); }
        }
        if (show == null) {
            for (String city : CITIES) for (Movie movie : allMovies()) {
                for (int day = 0; day < 7; day++) shows(movie.id(), city, LocalDate.now(INDIA).plusDays(day));
            }
            show = showCatalog.get(id);
        }
        if (show == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Showtime not found.");
        return show;
    }

    public void validateCity(String city) {
        if (city == null || !city.trim().matches("[\\p{L}][\\p{L}\\p{M} .()'-]{1,79}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid city or town name.");
        }
    }
    private String clean(String value) { return value == null ? "" : value.trim(); }
    public String citySlug(String city) {
        String slug = city.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        return slug.isBlank() ? "place-" + Integer.toHexString(city.toLowerCase(Locale.ROOT).hashCode()) : slug;
    }
    private String areaOf(String cinema) { int split = cinema.indexOf(" · "); return split < 0 ? "" : cinema.substring(split + 3); }
    private List<String> cinemas(String city) {
        return switch (city) {
            case "Bengaluru" -> List.of("PVR: Orion Mall · Rajajinagar", "INOX: Nexus Shantiniketan · Whitefield", "Cinepolis: Royal Meenakshi Mall · Bannerghatta Road");
            case "Mumbai" -> List.of("PVR: Lido · Juhu", "INOX Megaplex · Borivali", "Cinepolis: Nexus Seawoods · Navi Mumbai");
            case "Delhi NCR" -> List.of("PVR: Select Citywalk · Saket", "INOX: Nehru Place · South Delhi", "Cinepolis: DLF Avenue · Saket");
            case "Hyderabad" -> List.of("PVR: Next Galleria · Punjagutta", "AMB Cinemas · Gachibowli", "INOX: GVK One · Banjara Hills");
            case "Chennai" -> List.of("PVR: Sathyam · Royapettah", "INOX: Luxe · Velachery", "AGS Cinemas · T. Nagar");
            case "Pune" -> List.of("PVR: Pavilion Mall · Senapati Bapat Road", "Cinepolis: Seasons Mall · Magarpatta", "INOX: Amanora Town Centre · Hadapsar");
            default -> List.of("CineBook Preview Hall · " + city, "Community Cinema · " + city, "City Centre Screens · " + city);
        };
    }
}
