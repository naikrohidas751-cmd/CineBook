package com.cinebook;

import com.cinebook.service.AuthService;
import com.cinebook.service.BookingService;
import com.cinebook.service.SeatHoldService;
import com.cinebook.repository.SeatHoldRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "CINEBOOK_JWT_SECRET=dGVzdC1jaW5lYm9vay1qd3Qta2V5LWZvci1qdW5pdC10ZXN0cw==")
@AutoConfigureMockMvc
@ActiveProfiles("local")
class BookingWorkflowTests {
    @Autowired
    private BookingService bookingService;
    @Autowired
    private AuthService authService;
    @Autowired
    private SeatHoldRepository seatHoldRepository;
    @Autowired
    private SeatHoldService seatHoldService;
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @Transactional
    void customerCanHoldAndConfirmASeat() {
        var session = authService.register("Test Customer",
                "customer-" + UUID.randomUUID() + "@example.test", "test-password-123");
        var showtime = bookingService.shows("avengers-doomsday", "Bengaluru",
                LocalDate.now().plusDays(1)).getFirst();
        List<Seat> availableSeats = bookingService.seats(showtime.id()).stream()
                .filter(candidate -> "available".equals(candidate.status()))
                .limit(2).toList();
        String seat = availableSeats.getFirst().id();
        var hold = bookingService.createHold(new BookingHoldRequest(showtime.id(), List.of(seat)),
                session.user().id());
        var additionalHold = bookingService.createHold(
                new BookingHoldRequest(showtime.id(), List.of(availableSeats.get(1).id())),
                session.user().id());
        assertTrue(seatHoldService.seatsForActiveHold(
                hold.holdToken(), session.user().id()).isEmpty());
        var request = new CreateBookingRequest("avengers-doomsday", "Bengaluru", showtime.id(),
                List.of(availableSeats.get(1).id()), session.user().name(), session.user().email(), "9876543210",
                "", List.of(), "demo-upi", additionalHold.holdToken());

        Booking booking = bookingService.book(request, session.user());

        assertEquals(List.of(availableSeats.get(1).id()), booking.seats());
        assertFalse(booking.confirmationCode().isBlank());
        assertTrue(seatHoldService.seatsForActiveHold(
                additionalHold.holdToken(), session.user().id()).isEmpty());
        Booking persistedBooking = bookingService.booking(booking.confirmationCode());
        assertEquals(booking.confirmationCode(), persistedBooking.confirmationCode());
        assertEquals(booking.seats(), persistedBooking.seats());
        assertEquals(0, booking.total().compareTo(persistedBooking.total()));
    }

    @Test
    void seatPricesAreBasedOnTheShowPriceAndCategory() {
        var showtime = bookingService.shows("avengers-doomsday", "Bengaluru",
                LocalDate.now().plusDays(1)).getFirst();
        List<Seat> seats = bookingService.seats(showtime.id());

        assertEquals(showtime.price(), seats.stream().filter(seat -> seat.id().equals("A1"))
                .findFirst().orElseThrow().price());
        assertEquals(showtime.price().add(java.math.BigDecimal.valueOf(50)),
                seats.stream().filter(seat -> seat.id().equals("D1")).findFirst().orElseThrow().price());
        assertEquals(showtime.price().add(java.math.BigDecimal.valueOf(300)),
                seats.stream().filter(seat -> seat.id().equals("G1")).findFirst().orElseThrow().price());
    }

    @Test
    @Transactional
    void expiredSeatHoldsCannotBeConfirmed() {
        var session = authService.register("Test Customer",
                "expired-" + UUID.randomUUID() + "@example.test", "test-password-123");
        String expiredTokenHash = UUID.randomUUID().toString();
        seatHoldRepository.create("expired-show-" + UUID.randomUUID(), List.of("A1"), expiredTokenHash,
                session.user().id(), Instant.now().minusSeconds(1));

        assertTrue(seatHoldRepository.seatsForActiveHold(expiredTokenHash, session.user().id(),
                Instant.now()).isEmpty());
    }

    @Test
    @Transactional
    void issuedJwtAuthenticatesAndLogoutRevokesIt() throws Exception {
        String email = "jwt-" + UUID.randomUUID() + "@example.test";
        authService.register("Test Customer", email, "test-password-123");
        String loginJson = objectMapper.writeValueAsString(Map.of("email", email, "password", "test-password-123"));
        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(loginJson))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(loginResponse).path("token").asText();

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidLoginRequestReturnsStructuredValidationErrors() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }
}
