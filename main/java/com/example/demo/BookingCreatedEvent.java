package com.example.demo;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record BookingCreatedEvent(String eventType, String confirmationCode, String movieId,
                                  String movieTitle, String city, String cinema, LocalDate showDate,
                                  String showTime, List<String> seats, BigDecimal total, Instant bookedAt) { }
