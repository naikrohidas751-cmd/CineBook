package com.cinebook;

public record AccountBookingResponse(Booking booking, String bookingStatus, String paymentStatus) { }
