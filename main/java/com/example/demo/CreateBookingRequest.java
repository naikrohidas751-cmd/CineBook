package com.example.demo;

import java.util.List;

public record CreateBookingRequest(String movieId, String city, String showtimeId,
                                   List<String> seats, String customerName,
                                   String email, String phone, String promoCode,
                                   List<String> foodItems, String paymentMethod, String holdToken) {
    public CreateBookingRequest(String movieId, String city, String showtimeId,
                                List<String> seats, String customerName,
                                String email, String phone) {
        this(movieId, city, showtimeId, seats, customerName, email, phone, "", List.of(), "demo-upi", "");
    }
}
