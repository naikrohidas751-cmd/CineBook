package com.example.demo;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/admin")
public class AdminCatalogController {
    private static final Pattern ID = Pattern.compile("[a-z0-9][a-z0-9-]{1,79}");
    private final JdbcTemplate jdbc;
    private final AuthService auth;

    public AdminCatalogController(JdbcTemplate jdbc, AuthService auth) {
        this.jdbc = jdbc;
        this.auth = auth;
    }

    @GetMapping("/movies")
    public List<Map<String, Object>> movies(@RequestHeader(value="Authorization", required=false) String authorization) {
        admin(authorization);
        return jdbc.queryForList("SELECT * FROM catalog_movies ORDER BY title");
    }

    @PostMapping("/movies")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createMovie(@RequestHeader(value="Authorization", required=false) String authorization,
                                            @RequestBody AdminMovieRequest movie) {
        admin(authorization); validateMovie(movie);
        try {
            jdbc.update("INSERT INTO catalog_movies (id,title,genre,runtime_minutes,rating,synopsis,poster,languages_csv,format,release_label,interest,backdrop,active,updated_at) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,TRUE,?)",
                    movie.id().trim().toLowerCase(Locale.ROOT), movie.title().trim(), movie.genre().trim(), movie.runtimeMinutes(),
                    movie.rating().trim(), movie.synopsis().trim(), clean(movie.poster()), String.join(",", movie.languages()),
                    cleanDefault(movie.format(), "2D"), cleanDefault(movie.releaseLabel(), "Now showing"),
                    cleanDefault(movie.interest(), "New listing"), clean(movie.backdrop()), Timestamp.from(Instant.now()));
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That movie ID is already in the catalogue.");
        }
        return jdbc.queryForMap("SELECT * FROM catalog_movies WHERE id=?", movie.id().trim().toLowerCase(Locale.ROOT));
    }

    @PutMapping("/movies/{id}")
    public Map<String, Object> updateMovie(@RequestHeader(value="Authorization", required=false) String authorization,
                                            @PathVariable String id, @RequestBody AdminMovieRequest movie) {
        admin(authorization); validateMovie(movie);
        if (!id.equalsIgnoreCase(movie.id())) throw bad("Movie ID in the URL and form must match.");
        int updated = jdbc.update("UPDATE catalog_movies SET title=?,genre=?,runtime_minutes=?,rating=?,synopsis=?,poster=?,languages_csv=?,format=?,release_label=?,interest=?,backdrop=?,active=TRUE,updated_at=? WHERE id=?",
                movie.title().trim(), movie.genre().trim(), movie.runtimeMinutes(), movie.rating().trim(), movie.synopsis().trim(),
                clean(movie.poster()), String.join(",", movie.languages()), cleanDefault(movie.format(), "2D"),
                cleanDefault(movie.releaseLabel(), "Now showing"), cleanDefault(movie.interest(), "New listing"),
                clean(movie.backdrop()), Timestamp.from(Instant.now()), id.toLowerCase(Locale.ROOT));
        if (updated == 0) throw notFound("Movie not found.");
        return jdbc.queryForMap("SELECT * FROM catalog_movies WHERE id=?", id.toLowerCase(Locale.ROOT));
    }

    @DeleteMapping("/movies/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMovie(@RequestHeader(value="Authorization", required=false) String authorization, @PathVariable String id) {
        admin(authorization);
        if (jdbc.update("UPDATE catalog_movies SET active=FALSE,updated_at=? WHERE id=?", Timestamp.from(Instant.now()), id.toLowerCase(Locale.ROOT)) == 0) throw notFound("Movie not found.");
    }

    @GetMapping("/theatres")
    public List<Map<String, Object>> theatres(@RequestHeader(value="Authorization", required=false) String authorization) {
        admin(authorization); return jdbc.queryForList("SELECT * FROM cinema_theatres ORDER BY city,name");
    }

    @PostMapping("/theatres")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createTheatre(@RequestHeader(value="Authorization", required=false) String authorization,
                                              @RequestBody TheatreRequest theatre) {
        admin(authorization); validateTheatre(theatre);
        try { jdbc.update("INSERT INTO cinema_theatres (id,name,city,address,active) VALUES (?,?,?,?,TRUE)", theatre.id().trim().toLowerCase(Locale.ROOT), theatre.name().trim(), theatre.city().trim(), theatre.address().trim()); }
        catch (org.springframework.dao.DataIntegrityViolationException e) { throw new ResponseStatusException(HttpStatus.CONFLICT, "That theatre ID already exists."); }
        return jdbc.queryForMap("SELECT * FROM cinema_theatres WHERE id=?", theatre.id().trim().toLowerCase(Locale.ROOT));
    }

    @PutMapping("/theatres/{id}")
    public Map<String, Object> updateTheatre(@RequestHeader(value="Authorization", required=false) String authorization,
                                              @PathVariable String id, @RequestBody TheatreRequest theatre) {
        admin(authorization); validateTheatre(theatre);
        if (!id.equalsIgnoreCase(theatre.id())) throw bad("Theatre ID in the URL and form must match.");
        if (jdbc.update("UPDATE cinema_theatres SET name=?,city=?,address=?,active=TRUE WHERE id=?", theatre.name().trim(), theatre.city().trim(), theatre.address().trim(), id.toLowerCase(Locale.ROOT)) == 0) throw notFound("Theatre not found.");
        return jdbc.queryForMap("SELECT * FROM cinema_theatres WHERE id=?", id.toLowerCase(Locale.ROOT));
    }

    @DeleteMapping("/theatres/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTheatre(@RequestHeader(value="Authorization", required=false) String authorization, @PathVariable String id) {
        admin(authorization);
        if (jdbc.update("UPDATE cinema_theatres SET active=FALSE WHERE id=?", id.toLowerCase(Locale.ROOT)) == 0) throw notFound("Theatre not found.");
        jdbc.update("UPDATE cinema_screens SET active=FALSE WHERE theatre_id=?", id.toLowerCase(Locale.ROOT));
    }

    @GetMapping("/screens")
    public List<Map<String, Object>> screens(@RequestHeader(value="Authorization", required=false) String authorization) {
        admin(authorization); return jdbc.queryForList("SELECT s.*,t.name AS theatre_name,t.city FROM cinema_screens s JOIN cinema_theatres t ON t.id=s.theatre_id ORDER BY t.name,s.name");
    }

    @PostMapping("/screens")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createScreen(@RequestHeader(value="Authorization", required=false) String authorization,
                                             @RequestBody ScreenRequest screen) {
        admin(authorization); validateScreen(screen);
        try { jdbc.update("INSERT INTO cinema_screens (id,theatre_id,name,seat_count,formats,active) VALUES (?,?,?,?,?,TRUE)", screen.id().trim().toLowerCase(Locale.ROOT), screen.theatreId().trim().toLowerCase(Locale.ROOT), screen.name().trim(), screen.seatCount(), screen.formats().trim()); }
        catch (org.springframework.dao.DataIntegrityViolationException e) { throw new ResponseStatusException(HttpStatus.CONFLICT, "The screen ID already exists or its theatre is missing."); }
        return jdbc.queryForMap("SELECT * FROM cinema_screens WHERE id=?", screen.id().trim().toLowerCase(Locale.ROOT));
    }

    @PutMapping("/screens/{id}")
    public Map<String, Object> updateScreen(@RequestHeader(value="Authorization", required=false) String authorization,
                                             @PathVariable String id, @RequestBody ScreenRequest screen) {
        admin(authorization); validateScreen(screen);
        if (!id.equalsIgnoreCase(screen.id())) throw bad("Screen ID in the URL and form must match.");
        int count = jdbc.update("UPDATE cinema_screens SET theatre_id=?,name=?,seat_count=?,formats=?,active=TRUE WHERE id=?", screen.theatreId().trim().toLowerCase(Locale.ROOT), screen.name().trim(), screen.seatCount(), screen.formats().trim(), id.toLowerCase(Locale.ROOT));
        if (count == 0) throw notFound("Screen not found.");
        return jdbc.queryForMap("SELECT * FROM cinema_screens WHERE id=?", id.toLowerCase(Locale.ROOT));
    }

    @DeleteMapping("/screens/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteScreen(@RequestHeader(value="Authorization", required=false) String authorization, @PathVariable String id) {
        admin(authorization);
        if (jdbc.update("UPDATE cinema_screens SET active=FALSE WHERE id=?", id.toLowerCase(Locale.ROOT)) == 0) throw notFound("Screen not found.");
    }

    @GetMapping("/shows")
    public List<Map<String, Object>> managedShows(@RequestHeader(value="Authorization", required=false) String authorization) {
        admin(authorization); return jdbc.queryForList("SELECT sh.*,m.title AS movie_title,s.name AS screen_name,t.name AS theatre_name,t.city FROM cinema_shows sh JOIN catalog_movies m ON m.id=sh.movie_id JOIN cinema_screens s ON s.id=sh.screen_id JOIN cinema_theatres t ON t.id=s.theatre_id ORDER BY sh.show_date,sh.show_time");
    }

    @PostMapping("/shows")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createShow(@RequestHeader(value="Authorization", required=false) String authorization,
                                           @RequestBody ShowRequest show) {
        admin(authorization); validateShow(show);
        try { jdbc.update("INSERT INTO cinema_shows (id,movie_id,screen_id,show_date,show_time,format,base_price,active) VALUES (?,?,?,?,?,?,?,TRUE)", show.id().trim().toLowerCase(Locale.ROOT), show.movieId().trim().toLowerCase(Locale.ROOT), show.screenId().trim().toLowerCase(Locale.ROOT), show.date(), show.time().trim(), show.format().trim(), show.price()); }
        catch (org.springframework.dao.DataIntegrityViolationException e) { throw new ResponseStatusException(HttpStatus.CONFLICT, "The show ID already exists or its movie/screen is missing."); }
        return jdbc.queryForMap("SELECT * FROM cinema_shows WHERE id=?", show.id().trim().toLowerCase(Locale.ROOT));
    }

    @PutMapping("/shows/{id}")
    public Map<String, Object> updateShow(@RequestHeader(value="Authorization", required=false) String authorization,
                                           @PathVariable String id, @RequestBody ShowRequest show) {
        admin(authorization); validateShow(show);
        if (!id.equalsIgnoreCase(show.id())) throw bad("Show ID in the URL and form must match.");
        int count = jdbc.update("UPDATE cinema_shows SET movie_id=?,screen_id=?,show_date=?,show_time=?,format=?,base_price=?,active=TRUE WHERE id=?", show.movieId().trim().toLowerCase(Locale.ROOT), show.screenId().trim().toLowerCase(Locale.ROOT), show.date(), show.time().trim(), show.format().trim(), show.price(), id.toLowerCase(Locale.ROOT));
        if (count == 0) throw notFound("Show not found.");
        return jdbc.queryForMap("SELECT * FROM cinema_shows WHERE id=?", id.toLowerCase(Locale.ROOT));
    }

    @DeleteMapping("/shows/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteShow(@RequestHeader(value="Authorization", required=false) String authorization, @PathVariable String id) {
        admin(authorization);
        if (jdbc.update("UPDATE cinema_shows SET active=FALSE WHERE id=?", id.toLowerCase(Locale.ROOT)) == 0) throw notFound("Show not found.");
    }

    private void admin(String authorization) { auth.requireAdmin(authorization); }
    private static void validateMovie(AdminMovieRequest m) {
        if (m == null || m.id() == null || !ID.matcher(m.id().trim().toLowerCase(Locale.ROOT)).matches()) throw bad("Movie ID must use lowercase letters, numbers and hyphens.");
        if (blank(m.title(),180) || blank(m.genre(),220) || blank(m.rating(),32) || blank(m.synopsis(),2000)) throw bad("Enter the movie title, genre, rating and synopsis.");
        if (m.runtimeMinutes() < 0 || m.runtimeMinutes() > 500 || m.languages() == null || m.languages().isEmpty() || String.join(",",m.languages()).length()>300) throw bad("Enter a valid runtime and at least one language.");
        if (m.poster()!=null && m.poster().length()>1000 || m.backdrop()!=null && m.backdrop().length()>1000) throw bad("Movie image URLs must be under 1,000 characters.");
    }
    private static void validateTheatre(TheatreRequest t) {
        if (t == null || t.id()==null || !ID.matcher(t.id().trim().toLowerCase(Locale.ROOT)).matches() || blank(t.name(),180) || blank(t.city(),80) || blank(t.address(),250)) throw bad("Enter a valid theatre ID, name, city and address.");
    }
    private static void validateScreen(ScreenRequest s) {
        if (s == null || s.id()==null || !ID.matcher(s.id().trim().toLowerCase(Locale.ROOT)).matches() || blank(s.theatreId(),80) || blank(s.name(),100) || s.seatCount()<1 || s.seatCount()>108 || blank(s.formats(),120)) throw bad("Enter a valid theatre, screen name, capacity from 1 to 108 and formats.");
    }
    private static void validateShow(ShowRequest s) {
        if (s == null || s.id()==null || !ID.matcher(s.id().trim().toLowerCase(Locale.ROOT)).matches() || blank(s.movieId(),80) || blank(s.screenId(),80) || s.date()==null || s.date().isBefore(LocalDate.now()) || s.date().isAfter(LocalDate.now().plusDays(365)) || blank(s.time(),20) || blank(s.format(),80) || s.price()==null || s.price().compareTo(BigDecimal.ZERO)<=0 || s.price().compareTo(BigDecimal.valueOf(5000))>0) throw bad("Enter a valid future show date, time, format and price.");
    }
    private static boolean blank(String value, int max) { return value == null || value.isBlank() || value.trim().length()>max; }
    private static String clean(String value) { return value == null ? "" : value.trim(); }
    private static String cleanDefault(String value,String fallback) { return value == null || value.isBlank() ? fallback : value.trim(); }
    private static ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST,message); }
    private static ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND,message); }

    public record AdminMovieRequest(String id, String title, String genre, int runtimeMinutes, String rating,
                                    String synopsis, String poster, List<String> languages, String format,
                                    String releaseLabel, String interest, String backdrop) { }
    public record TheatreRequest(String id, String name, String city, String address) { }
    public record ScreenRequest(String id, String theatreId, String name, int seatCount, String formats) { }
    public record ShowRequest(String id, String movieId, String screenId, LocalDate date, String time,
                              String format, BigDecimal price) { }
}
