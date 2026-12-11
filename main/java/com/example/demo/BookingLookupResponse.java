package com.example.demo;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record BookingLookupResponse(String confirmationCode, String movieTitle, String city, String cinema,
                                    LocalDate showDate, String showTime, String format, List<String> seats,
                                    BigDecimal ticketTotal, BigDecimal foodTotal, List<String> foodItems,
                                    String paymentMethod, BigDecimal total, Instant bookedAt) {
    public static BookingLookupResponse from(Booking booking) {
        return new BookingLookupResponse(booking.confirmationCode(), booking.movieTitle(), booking.city(),
                booking.cinema(), booking.showDate(), booking.showTime(), booking.format(), booking.seats(),
                booking.ticketTotal(), booking.foodTotal(), booking.foodItems(), booking.paymentMethod(),
                booking.total(), booking.bookedAt());
    }
}
