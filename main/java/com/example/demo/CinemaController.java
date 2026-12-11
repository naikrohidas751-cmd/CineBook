package com.example.demo;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api")
public class CinemaController {
    private final BookingService bookingService;
    private final MovieFeedService movieFeedService;
    public CinemaController(BookingService bookingService, MovieFeedService movieFeedService) {
        this.bookingService = bookingService;
        this.movieFeedService = movieFeedService;
    }

    @GetMapping("/cities")
    public List<String> cities() { return bookingService.cities(); }
    @GetMapping("/movies")
    public List<Movie> movies(@RequestParam(defaultValue = "Bengaluru") String city) { return bookingService.movies(city); }
    @GetMapping("/catalog/status")
    public MovieFeedService.FeedStatus catalogStatus() { return movieFeedService.status(); }
    @GetMapping("/offers/{code}")
    public Map<String, Object> offer(@PathVariable String code, @RequestParam BigDecimal subtotal) {
        BigDecimal discount = bookingService.offerDiscount(code, subtotal);
        return Map.of("code", code.toUpperCase(), "discount", discount,
                "message", code.equalsIgnoreCase("CINEGIFT200") ? "₹200 gift discount applied." : "10% offer applied (up to ₹100).");
    }
    @GetMapping("/shows")
    public List<Showtime> shows(@RequestParam String movieId, @RequestParam String city,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return bookingService.shows(movieId, city, date);
    }
    @GetMapping("/shows/{showtimeId}/seats")
    public List<Seat> seats(@PathVariable String showtimeId) { return bookingService.seats(showtimeId); }
    @PostMapping("/bookings")
    public Booking book(@RequestBody CreateBookingRequest request) { return bookingService.book(request); }
    @GetMapping("/bookings/{code}")
    public BookingLookupResponse booking(@PathVariable String code) {
        return BookingLookupResponse.from(bookingService.booking(code));
    }
}
