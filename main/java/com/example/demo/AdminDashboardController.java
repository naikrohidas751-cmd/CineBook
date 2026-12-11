package com.example.demo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminDashboardController {
    private final BookingService bookingService;
    private final String adminKey;

    public AdminDashboardController(BookingService bookingService,
                                    @Value("${cinebook.admin.key}") String adminKey) {
        this.bookingService = bookingService;
        this.adminKey = adminKey;
    }

    @GetMapping("/bookings")
    public List<Booking> bookings(@RequestHeader(value = "Authorization", required = false) String authorization) {
        requireAdmin(authorization);
        return bookingService.allBookings();
    }

    private void requireAdmin(String authorization) {
        String token = authorization != null && authorization.startsWith("Bearer ")
                ? authorization.substring(7) : "";
        boolean valid = MessageDigest.isEqual(adminKey.getBytes(StandardCharsets.UTF_8),
                token.getBytes(StandardCharsets.UTF_8));
        if (adminKey.isBlank() || !valid) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Valid dashboard key required.");
        }
    }
}
