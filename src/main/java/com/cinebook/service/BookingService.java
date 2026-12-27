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
public class BookingService {
    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final Map<String, BigDecimal> FOOD_MENU = Map.of(
            "popcorn", BigDecimal.valueOf(180), "soda", BigDecimal.valueOf(120),
            "combo", BigDecimal.valueOf(260));
    private final ConcurrentMap<String, Booking> bookings = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Boolean> reservedSeats = new ConcurrentHashMap<>();
    private final JdbcTemplate jdbc;
    private final ApplicationEventPublisher eventPublisher;
    private final SeatHoldService seatHoldService;
    private final CinemaCatalogService catalog;

    public BookingService(JdbcTemplate jdbc, ApplicationEventPublisher eventPublisher, SeatHoldService seatHoldService,
                          CinemaCatalogService catalog) {
        this.jdbc = jdbc;
        this.eventPublisher = eventPublisher;
        this.seatHoldService = seatHoldService;
        this.catalog = catalog;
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

    public List<String> cities() { return catalog.cities(); }
    public List<Movie> movies(String city) { return catalog.movies(city); }
    public List<Theatre> theatres(String city) { return catalog.theatres(city); }
    public Theatre theatre(String id) { return catalog.theatre(id); }
    public List<CinemaScreen> screensForTheatre(String id) { return catalog.screensForTheatre(id); }
    public Movie movie(String id) { return catalog.movie(id); }
    public List<Showtime> shows(String movieId, String city, LocalDate date) {
        return catalog.shows(movieId, city, date);
    }
    public List<Seat> seats(String showtimeId) { return catalog.seats(showtimeId); }

    @Transactional
    public BookingHoldResponse createHold(BookingHoldRequest request, String userId) {
        if (request == null || request.seats() == null || request.seats().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose your seats first.");
        }
        Showtime show = catalog.findShow(request.showtimeId());
        return seatHoldService.createHold(request, userId, show, catalog.seats(show.id()));
    }

    public void releaseHold(String token, String userId) {
        seatHoldService.releaseHold(token, userId);
    }

    @Scheduled(fixedDelay = 60_000)
    public void expireSeatHolds() {
        seatHoldService.expireSeatHolds();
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
        Showtime show = catalog.findShow(request.showtimeId());
        Movie movie = catalog.movie(request.movieId());
        catalog.validateCity(request.city());
        if (!show.id().startsWith(request.movieId() + "-" + catalog.citySlug(request.city()) + "-")) {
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
        catalog.seats(show.id()).forEach(seat -> inventory.put(seat.id(), seat));
        String holdToken = request.holdToken() == null ? "" : request.holdToken().trim();
        Set<String> ownedHeldSeats = seatHoldService.seatsForActiveHold(holdToken, account.id());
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
            if (!holdToken.isBlank()) seatHoldService.releaseHold(holdToken, account.id());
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

    private String clean(String value) { return value == null ? "" : value.trim(); }
}
