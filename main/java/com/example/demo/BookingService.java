package com.example.demo;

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
import java.security.SecureRandom;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class BookingService {
    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final SecureRandom HOLD_RANDOM = new SecureRandom();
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
    private static final Map<String, BigDecimal> FOOD_MENU = Map.of(
            "popcorn", BigDecimal.valueOf(180), "soda", BigDecimal.valueOf(120),
            "combo", BigDecimal.valueOf(260));
    private final List<Movie> movies = List.of(
            new Movie("avengers-doomsday", "Avengers: Doomsday", "Action / Adventure / Fantasy / Sci-Fi", 155, "UA 16+",
                    "Three beloved heroes from distinct universes are pulled onto a collision course with an existential threat.",
                    "https://assets-in.bmscdn.com/iedb/movies/images/mobile/thumbnail/xlarge/avengers-doomsday-et00439706-1796383342.jpg",
                    List.of("English", "Hindi", "Tamil", "Telugu"), "2D · IMAX", "Releasing 17 Dec", "1.4M+ interested"),
            new Movie("dune-part-three", "Dune: Part Three", "Action / Adventure / Drama / Sci-Fi", 150, "UA 16+",
                    "Paul Atreides faces the consequences of his reign as old allies return and new threats emerge.",
                    "https://assets-in.bmscdn.com/iedb/movies/images/mobile/thumbnail/xlarge/dune-part-three-et00491771-1796455812.jpg",
                    List.of("English", "Hindi"), "2D · IMAX", "Releasing 18 Dec", "150K+ interested"),
            new Movie("hexed", "Hexed", "Adventure / Animation / Comedy / Fantasy", 103, "UA 13+",
                    "An awkward teenager discovers their quirks may be magical and gets swept into a secret world.",
                    "https://assets-in.bmscdn.com/iedb/movies/images/mobile/thumbnail/xlarge/hexed-et00504799-1782389903.jpg",
                    List.of("English", "Hindi"), "2D · 4DX", "In cinemas", "9/10 audience rating"),
            new Movie("wildwood", "Wildwood", "Animation / Adventure / Fantasy", 110, "UA 13+",
                    "A girl enters a mysterious forest on a quest to save her baby brother.",
                    "https://assets-in.bmscdn.com/iedb/movies/images/mobile/thumbnail/xlarge/wildwood-et00516584-1789022312.jpg",
                    List.of("English", "Hindi"), "2D", "In cinemas", "Audience favourite"),
            new Movie("ramayana", "Ramayana", "Action / Adventure / Drama", 175, "U",
                    "An epic retelling of the timeless story of Rama, Sita, and the journey that binds them.",
                    "", List.of("Hindi", "Kannada", "Telugu", "Tamil", "Malayalam"), "2D · IMAX", "In cinemas", "Now showing"),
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
    private final ConcurrentMap<String, Booking> bookings = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Boolean> reservedSeats = new ConcurrentHashMap<>();
    private final Map<String, Showtime> showCatalog = new ConcurrentHashMap<>();
    private final JdbcTemplate jdbc;
    private final MovieFeedService movieFeed;
    private final ApplicationEventPublisher eventPublisher;

    public BookingService(JdbcTemplate jdbc, MovieFeedService movieFeed, ApplicationEventPublisher eventPublisher) {
        this.jdbc = jdbc;
        this.movieFeed = movieFeed;
        this.eventPublisher = eventPublisher;
    }

    @PostConstruct
    public void restoreBookings() {
        jdbc.query("SELECT * FROM bookings", rs -> {
            Booking booking = mapBooking(rs);
            bookings.put(booking.confirmationCode(), booking);
        });
        jdbc.query("SELECT showtime_id, seat_id FROM reserved_seats", rs -> {
            reservedSeats.put(rs.getString("showtime_id") + ":" + rs.getString("seat_id"), true);
        });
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
        return List.copyOf(catalog.values());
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
        jdbc.update("DELETE FROM seat_holds WHERE expires_at<=?", Timestamp.from(Instant.now()));
        Set<String> heldSeats = new HashSet<>(jdbc.query("SELECT seat_id FROM seat_holds WHERE showtime_id=? AND expires_at>?",
                (rs, row) -> rs.getString(1), showtimeId, Timestamp.from(Instant.now())));
        Set<String> bookedSeats = new HashSet<>(jdbc.query("SELECT seat_id FROM reserved_seats WHERE showtime_id=?",
                (rs, row) -> rs.getString(1), showtimeId));
        List<Seat> result = new ArrayList<>();
        for (int sequence = 0; sequence < seatLimit; sequence++) {
            int rowIndex = sequence / 12;
            int number = sequence % 12 + 1;
            String row = ROWS.get(rowIndex);
            String id = row + number;
            String category = rowIndex < 3 ? "Normal" : rowIndex < 6 ? "Silver" : "Comfort";
            BigDecimal price = switch (category) {
                case "Normal" -> BigDecimal.valueOf(200);
                case "Silver" -> BigDecimal.valueOf(250);
                default -> BigDecimal.valueOf(500);
            };
            boolean sold = (sequence * 7 + number * 3 + row.charAt(0)) % 19 == 0
                    || bookedSeats.contains(id) || reservedSeats.containsKey(showtimeId + ":" + id);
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

    @Transactional
    public BookingHoldResponse createHold(BookingHoldRequest request, String userId) {
        if (request == null || request.seats() == null || request.seats().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose your seats first.");
        }
        if (request.seats().size() > 10) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You can hold up to 10 seats.");
        Showtime show = findShow(request.showtimeId());
        List<String> selected = request.seats().stream().map(id -> id == null ? "" : id.trim().toUpperCase(Locale.ROOT)).distinct().toList();
        if (selected.size() != request.seats().size()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A seat was selected more than once.");
        Map<String, Seat> inventory = new LinkedHashMap<>();
        seats(show.id()).forEach(seat -> inventory.put(seat.id(), seat));
        for (String seatId : selected) {
            Seat seat = inventory.get(seatId);
            if (seat == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid seat: " + seatId);
            if (!"available".equals(seat.status())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Seat " + seatId + " is no longer available.");
        }
        byte[] random = new byte[32];
        HOLD_RANDOM.nextBytes(random);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        String tokenHash = sha256(token);
        Instant expiresAt = Instant.now().plusSeconds(8 * 60L);
        try {
            jdbc.batchUpdate("INSERT INTO seat_holds (showtime_id,seat_id,hold_token_hash,user_id,expires_at) VALUES (?,?,?,?,?)",
                    selected, selected.size(), (ps, seat) -> {
                        ps.setString(1, show.id()); ps.setString(2, seat); ps.setString(3, tokenHash);
                        ps.setString(4, userId); ps.setTimestamp(5, Timestamp.from(expiresAt));
                    });
            Integer bookedWhileHolding = jdbc.queryForObject("SELECT COUNT(*) FROM reserved_seats WHERE showtime_id=? AND seat_id IN (" +
                    String.join(",", selected.stream().map(ignored -> "?").toList()) + ")", Integer.class,
                    prepend(show.id(), selected));
            if (bookedWhileHolding != null && bookedWhileHolding > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "One of those seats was booked just now. Please choose again.");
            }
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A seat was just selected by another customer. Please choose again.");
        }
        return new BookingHoldResponse(token, show.id(), selected, expiresAt);
    }

    @Transactional
    public void releaseHold(String token, String userId) {
        if (token == null || token.length() < 40 || token.length() > 100) return;
        jdbc.update("DELETE FROM seat_holds WHERE hold_token_hash=? AND user_id=?", sha256(token), userId);
    }

    @Scheduled(fixedDelay = 60_000)
    public void expireSeatHolds() {
        jdbc.update("DELETE FROM seat_holds WHERE expires_at<=?", Timestamp.from(Instant.now()));
    }

    public BigDecimal offerDiscount(String code, BigDecimal ticketSubtotal) {
        String normalized = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        BigDecimal subtotal = ticketSubtotal == null ? BigDecimal.ZERO : ticketSubtotal;
        return switch (normalized) {
            case "CINEBOOK10" -> subtotal.multiply(new BigDecimal("0.10"))
                    .min(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP);
            case "CINEGIFT200" -> {
                if (subtotal.compareTo(BigDecimal.valueOf(1000)) < 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CINEGIFT200 applies to ticket totals of ₹1,000 or more.");
                }
                yield BigDecimal.valueOf(200);
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "That offer or gift code is not valid.");
        };
    }

    @Transactional
    public Booking book(CreateBookingRequest request) {
        return book(request, null);
    }

    @Transactional
    public Booking book(CreateBookingRequest request, AccountPrincipal account) {
        if (request == null || request.seats() == null || request.seats().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose your seats first.");
        }
        if (request.seats().size() > 10) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You can book up to 10 seats per order.");
        if (account == null || request.holdToken() == null || request.holdToken().isBlank()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Reserve your seats before confirming the booking.");
        }
        Showtime show = findShow(request.showtimeId());
        Movie movie = movie(request.movieId());
        validateCity(request.city());
        if (!show.id().startsWith(request.movieId() + "-" + citySlug(request.city()) + "-")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "That show does not match the selected movie and city.");
        }
        String name = account == null ? clean(request.customerName()) : account.name();
        String email = account == null ? clean(request.email()).toLowerCase(Locale.ROOT) : account.email();
        String phone = clean(request.phone());
        if (name.length() < 2 || name.length() > 80) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter your name.");
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid email address.");
        if (!phone.replaceAll("\\D", "").matches("[0-9]{10,13}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid mobile number.");
        List<String> seats = request.seats().stream().map(String::trim).map(String::toUpperCase).distinct().toList();
        if (seats.size() != request.seats().size()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A seat was selected more than once.");
        Map<String, Seat> inventory = new LinkedHashMap<>();
        seats(show.id()).forEach(seat -> inventory.put(seat.id(), seat));
        Set<String> ownedHeldSeats = new HashSet<>();
        String holdToken = request.holdToken() == null ? "" : request.holdToken().trim();
        ownedHeldSeats.addAll(jdbc.query("SELECT seat_id FROM seat_holds WHERE hold_token_hash=? AND user_id=? AND expires_at>?",
                (rs, row) -> rs.getString(1), sha256(holdToken), account.id(), Timestamp.from(Instant.now())));
        if (!ownedHeldSeats.containsAll(seats) || ownedHeldSeats.size() != seats.size()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Your seat hold expired. Please choose your seats again.");
        }
        BigDecimal ticketTotal = BigDecimal.ZERO;
        List<String> claimed = new ArrayList<>();
        for (String seatId : seats) {
            Seat seat = inventory.get(seatId);
            if (seat == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid seat: " + seatId);
            if ("sold".equals(seat.status()) || ("held".equals(seat.status()) && !ownedHeldSeats.contains(seatId))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Seat " + seatId + " is no longer available.");
            }
            ticketTotal = ticketTotal.add(seat.price());
        }
        BigDecimal fee = BigDecimal.valueOf(30);
        BigDecimal tax = fee.multiply(BigDecimal.valueOf(0.18)).setScale(2, RoundingMode.HALF_UP);
        List<String> foodItems = request.foodItems() == null ? List.of() : request.foodItems().stream()
                .map(item -> item == null ? "" : item.trim().toLowerCase(Locale.ROOT)).toList();
        if (foodItems.size() > 20) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose up to 20 snack items.");
        BigDecimal foodTotal = BigDecimal.ZERO;
        for (String item : foodItems) {
            BigDecimal price = FOOD_MENU.get(item);
            if (price == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "That snack is not on the demo menu.");
            foodTotal = foodTotal.add(price);
        }
        String paymentMethod = request.paymentMethod() == null ? "demo-upi" : request.paymentMethod().trim().toLowerCase(Locale.ROOT);
        if (!List.of("demo-upi", "demo-card", "pay-at-counter").contains(paymentMethod)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a demo payment option.");
        }
        BigDecimal discount = request.promoCode() == null || request.promoCode().isBlank()
                ? BigDecimal.ZERO : offerDiscount(request.promoCode(), ticketTotal);
        for (String seatId : seats) {
            String key = show.id() + ":" + seatId;
            if (reservedSeats.putIfAbsent(key, true) != null) {
                claimed.forEach(reservedSeats::remove);
                throw new ResponseStatusException(HttpStatus.CONFLICT, "A seat was just booked. Please choose again.");
            }
            claimed.add(key);
        }
        Booking booking = new Booking(UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT),
                movie.id(), movie.title(), request.city(), show.cinema(), show.date(), show.time(), show.format(),
                seats, name, email, phone, ticketTotal, fee, tax, foodTotal, foodItems, paymentMethod,
                ticketTotal.add(fee).add(tax).add(foodTotal).subtract(discount).max(BigDecimal.ZERO), java.time.Instant.now());
        try {
            jdbc.update("INSERT INTO bookings (confirmation_code,movie_id,movie_title,city,cinema,show_date,show_time,show_format,seats,customer_name,email,phone,ticket_total,convenience_fee,tax,food_total,food_items,payment_method,total,booked_at) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    booking.confirmationCode(), booking.movieId(), booking.movieTitle(), booking.city(), booking.cinema(),
                    booking.showDate(), booking.showTime(), booking.format(), String.join(",", booking.seats()),
                    booking.customerName(), booking.email(), booking.phone(), booking.ticketTotal(),
                    booking.convenienceFee(), booking.tax(), booking.foodTotal(), String.join(",", booking.foodItems()),
                    booking.paymentMethod(), booking.total(), Timestamp.from(booking.bookedAt()));
            jdbc.batchUpdate("INSERT INTO reserved_seats (showtime_id,seat_id,confirmation_code) VALUES (?,?,?)",
                    seats, seats.size(), (ps, seat) -> {
                        ps.setString(1, show.id()); ps.setString(2, seat); ps.setString(3, booking.confirmationCode());
                    });
            if (account != null) {
                jdbc.update("INSERT INTO user_bookings (user_id,confirmation_code) VALUES (?,?)", account.id(), booking.confirmationCode());
            }
            String paymentStatus = "pay-at-counter".equals(paymentMethod) ? "COUNTER_PENDING" : "DEMO_NOT_CHARGED";
            Timestamp now = Timestamp.from(booking.bookedAt());
            jdbc.update("INSERT INTO payment_records (payment_id,confirmation_code,method,status,amount,provider_reference,created_at,updated_at) VALUES (?,?,?,?,?,?,?,?)",
                    UUID.randomUUID().toString(), booking.confirmationCode(), paymentMethod, paymentStatus,
                    booking.total(), null, now, now);
            jdbc.update("INSERT INTO booking_statuses (confirmation_code,status,updated_at) VALUES (?,?,?)",
                    booking.confirmationCode(), "pay-at-counter".equals(paymentMethod) ? "COUNTER_PENDING" : "DEMO_BOOKED", now);
            if (!holdToken.isBlank()) jdbc.update("DELETE FROM seat_holds WHERE hold_token_hash=?", sha256(holdToken));
        } catch (DataIntegrityViolationException error) {
            claimed.forEach(reservedSeats::remove);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A seat was just booked. Please choose again.");
        } catch (RuntimeException error) {
            claimed.forEach(reservedSeats::remove);
            throw error;
        }
        bookings.put(booking.confirmationCode(), booking);
        eventPublisher.publishEvent(new BookingCreatedEvent("booking.created", booking.confirmationCode(),
                booking.movieId(), booking.movieTitle(), booking.city(), booking.cinema(), booking.showDate(),
                booking.showTime(), booking.seats(), booking.total(), booking.bookedAt()));
        return booking;
    }

    public Booking booking(String code) {
        Booking booking = bookings.get(code.toUpperCase(Locale.ROOT));
        if (booking == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found.");
        return booking;
    }

    public List<Booking> allBookings() {
        return jdbc.query("SELECT * FROM bookings ORDER BY booked_at DESC", (rs, rowNum) -> mapBooking(rs));
    }

    public List<AccountBookingResponse> bookingsForUser(String userId) {
        return jdbc.query("SELECT b.*,COALESCE(bs.status,'CONFIRMED') AS booking_status,COALESCE(p.status,'DEMO_NOT_CHARGED') AS payment_status " +
                        "FROM bookings b JOIN user_bookings ub ON ub.confirmation_code=b.confirmation_code " +
                        "LEFT JOIN booking_statuses bs ON bs.confirmation_code=b.confirmation_code " +
                        "LEFT JOIN payment_records p ON p.confirmation_code=b.confirmation_code " +
                        "WHERE ub.user_id=? ORDER BY b.booked_at DESC",
                (rs, rowNum) -> new AccountBookingResponse(mapBooking(rs), rs.getString("booking_status"), rs.getString("payment_status")), userId);
    }

    @Transactional
    public String cancelBooking(String confirmationCode, String userId) {
        String code = confirmationCode == null ? "" : confirmationCode.trim().toUpperCase(Locale.ROOT);
        Integer owned = jdbc.queryForObject("SELECT COUNT(*) FROM user_bookings WHERE user_id=? AND confirmation_code=?", Integer.class, userId, code);
        if (owned == null || owned == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found in your account.");
        Booking booking = booking(code);
        String currentStatus = jdbc.query("SELECT status FROM booking_statuses WHERE confirmation_code=?", rs -> rs.next() ? rs.getString(1) : "CONFIRMED", code);
        if ("CANCELLED".equals(currentStatus)) throw new ResponseStatusException(HttpStatus.CONFLICT, "This booking is already cancelled.");
        LocalDateTime begins;
        try { begins = LocalDateTime.of(booking.showDate(), LocalTime.parse(booking.showTime().trim(), DateTimeFormatter.ofPattern("h:mm a", Locale.US))); }
        catch (RuntimeException e) { throw new ResponseStatusException(HttpStatus.CONFLICT, "This preview show cannot be cancelled online."); }
        if (!Instant.now().isBefore(begins.atZone(INDIA).toInstant())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Bookings can only be cancelled before the show begins. Demo payments are not refunded.");
        }
        List<SeatReservation> reservations = jdbc.query("SELECT showtime_id,seat_id FROM reserved_seats WHERE confirmation_code=?",
                (rs, row) -> new SeatReservation(rs.getString("showtime_id"), rs.getString("seat_id")), code);
        jdbc.update("DELETE FROM reserved_seats WHERE confirmation_code=?", code);
        for (SeatReservation reservation : reservations) reservedSeats.remove(reservation.showtimeId() + ":" + reservation.seatId());
        Timestamp now = Timestamp.from(Instant.now());
        int changed = jdbc.update("UPDATE booking_statuses SET status='CANCELLED',updated_at=? WHERE confirmation_code=?", now, code);
        if (changed == 0) jdbc.update("INSERT INTO booking_statuses (confirmation_code,status,updated_at) VALUES (?,?,?)", code, "CANCELLED", now);
        jdbc.update("UPDATE payment_records SET status=?,updated_at=? WHERE confirmation_code=?",
                "pay-at-counter".equals(booking.paymentMethod()) ? "COUNTER_CANCELLED" : "DEMO_CANCELLED", now, code);
        return "CANCELLED";
    }

    private record SeatReservation(String showtimeId, String seatId) { }

    private static String sha256(String value) {
        try { return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (Exception e) { throw new IllegalStateException("Secure booking hold could not be created.", e); }
    }

    private static Object[] prepend(Object first, List<String> rest) {
        Object[] values = new Object[rest.size() + 1];
        values[0] = first;
        for (int i = 0; i < rest.size(); i++) values[i + 1] = rest.get(i);
        return values;
    }

    private Booking mapBooking(ResultSet rs) throws SQLException {
        String foodItems = rs.getString("food_items");
        return new Booking(rs.getString("confirmation_code"), rs.getString("movie_id"),
                rs.getString("movie_title"), rs.getString("city"), rs.getString("cinema"),
                rs.getDate("show_date").toLocalDate(), rs.getString("show_time"), rs.getString("show_format"),
                List.of(rs.getString("seats").split(",")), rs.getString("customer_name"),
                rs.getString("email"), rs.getString("phone"), rs.getBigDecimal("ticket_total"),
                rs.getBigDecimal("convenience_fee"), rs.getBigDecimal("tax"), rs.getBigDecimal("food_total"),
                foodItems == null || foodItems.isBlank() ? List.of() : List.of(foodItems.split(",")),
                rs.getString("payment_method"), rs.getBigDecimal("total"), rs.getTimestamp("booked_at").toInstant());
    }

    private Showtime findShow(String id) {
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

    private void validateCity(String city) {
        if (city == null || !city.trim().matches("[\\p{L}][\\p{L}\\p{M} .()'-]{1,79}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid city or town name.");
        }
    }
    private String clean(String value) { return value == null ? "" : value.trim(); }
    private String citySlug(String city) {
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
