package com.example.demo;

import java.util.List;

public record BookingHoldRequest(String showtimeId, List<String> seats) { }
