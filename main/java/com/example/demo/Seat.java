package com.example.demo;

import java.math.BigDecimal;

public record Seat(String id, String row, int number, String category,
                   String status, BigDecimal price) { }
