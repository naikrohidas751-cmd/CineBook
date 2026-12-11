package com.example.demo;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Showtime(String id, String cinema, String area, String format, LocalDate date,
                       String time, BigDecimal price, String availability) { }
