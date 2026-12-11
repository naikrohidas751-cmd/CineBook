package com.example.demo;

import java.time.Instant;
import java.util.List;

public record BookingHoldResponse(String holdToken, String showtimeId, List<String> seats, Instant expiresAt) { }
