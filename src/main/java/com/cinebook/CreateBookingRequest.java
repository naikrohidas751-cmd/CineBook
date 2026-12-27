package com.cinebook;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateBookingRequest(@NotBlank @Size(max = 80) String movieId,
                                   @NotBlank @Size(max = 80) String city,
                                   @NotBlank @Size(max = 180) String showtimeId,
                                   @NotEmpty @Size(max = 10) List<@NotBlank @Size(max = 8) String> seats,
                                   @Size(max = 80) String customerName,
                                   @Size(max = 254) String email,
                                   @Size(max = 32) String phone,
                                   @Size(max = 80) String promoCode,
                                   @Size(max = 20) List<@Size(max = 32) String> foodItems,
                                   @Size(max = 32) String paymentMethod,
                                   @Size(max = 4096) String holdToken) {
    public CreateBookingRequest(String movieId, String city, String showtimeId,
                                List<String> seats, String customerName,
                                String email, String phone) {
        this(movieId, city, showtimeId, seats, customerName, email, phone, "", List.of(), "demo-upi", "");
    }
}
