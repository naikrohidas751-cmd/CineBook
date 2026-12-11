package com.example.demo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminDashboardController {
    private final BookingService bookingService;
    private final AuthService authService;
    private final JdbcTemplate jdbc;

    public AdminDashboardController(BookingService bookingService, AuthService authService, JdbcTemplate jdbc) {
        this.bookingService = bookingService;
        this.authService = authService;
        this.jdbc = jdbc;
    }

    @GetMapping("/bookings")
    public List<Booking> bookings(@RequestHeader(value = "Authorization", required = false) String authorization) {
        authService.requireAdmin(authorization);
        return bookingService.allBookings();
    }

    @GetMapping("/payments")
    public List<Map<String, Object>> payments(@RequestHeader(value = "Authorization", required = false) String authorization) {
        authService.requireAdmin(authorization);
        return jdbc.queryForList("SELECT p.payment_id,p.confirmation_code,p.method,p.status,p.amount,p.provider_reference,p.created_at,p.updated_at,b.movie_title,b.city,b.cinema " +
                "FROM payment_records p JOIN bookings b ON b.confirmation_code=p.confirmation_code ORDER BY p.created_at DESC");
    }
}
