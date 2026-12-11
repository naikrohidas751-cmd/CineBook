package com.example.demo;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record Booking(String confirmationCode, String movieId, String movieTitle, String city,
                      String cinema, LocalDate showDate, String showTime, String format,
                      List<String> seats, String customerName, String email, String phone,
                      BigDecimal ticketTotal, BigDecimal convenienceFee, BigDecimal tax,
                      BigDecimal foodTotal, List<String> foodItems, String paymentMethod,
                      BigDecimal total, Instant bookedAt) { }
