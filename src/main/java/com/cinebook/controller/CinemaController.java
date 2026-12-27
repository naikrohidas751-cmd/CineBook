package com.cinebook.controller;

import com.cinebook.*;
import com.cinebook.service.*;

import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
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
    @GetMapping("/movies/{movieId}")
    public Movie movie(@PathVariable String movieId) { return bookingService.movie(movieId); }
    @GetMapping("/theatres")
    public List<Theatre> theatres(@RequestParam(defaultValue = "Bengaluru") String city) { return bookingService.theatres(city); }
    @GetMapping("/theatres/{theatreId}")
    public Theatre theatre(@PathVariable String theatreId) { return bookingService.theatre(theatreId); }
    @GetMapping("/theatres/{theatreId}/screens")
    public List<CinemaScreen> screens(@PathVariable String theatreId) { return bookingService.screensForTheatre(theatreId); }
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
    @PostMapping({"/bookings", "/bookings/confirm"})
    @SecurityRequirement(name = "bearerAuth")
    public Booking book(@Valid @RequestBody CreateBookingRequest request,
                        @AuthenticationPrincipal AccountPrincipal account) {
        return bookingService.book(request, account);
    }
    @PostMapping("/bookings/hold")
    @SecurityRequirement(name = "bearerAuth")
    public BookingHoldResponse hold(@Valid @RequestBody BookingHoldRequest request,
                                    @AuthenticationPrincipal AccountPrincipal account) {
        return bookingService.createHold(request, account.id());
    }
    @DeleteMapping("/bookings/hold/{token}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    public void releaseHold(@PathVariable String token,
                            @AuthenticationPrincipal AccountPrincipal account) {
        bookingService.releaseHold(token, account.id());
    }
    @GetMapping("/bookings/my")
    @SecurityRequirement(name = "bearerAuth")
    public List<AccountBookingResponse> myBookings(@AuthenticationPrincipal AccountPrincipal account) {
        return bookingService.bookingsForUser(account.id());
    }
    @PostMapping("/bookings/{code}/cancel")
    @SecurityRequirement(name = "bearerAuth")
    public Map<String, String> cancelBooking(@PathVariable String code,
                                             @AuthenticationPrincipal AccountPrincipal account) {
        return Map.of("confirmationCode", code.toUpperCase(), "status", bookingService.cancelBooking(code, account.id()),
                "note", "Demo payments are not refunded.");
    }
    @GetMapping("/bookings/{code}")
    public BookingLookupResponse booking(@PathVariable String code) {
        return BookingLookupResponse.from(bookingService.booking(code));
    }
}
