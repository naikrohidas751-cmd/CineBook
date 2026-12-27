package com.cinebook.service;

import com.cinebook.BookingHoldRequest;
import com.cinebook.Seat;
import com.cinebook.Showtime;
import com.cinebook.repository.SeatHoldRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SeatHoldServiceTest {
    @Mock
    private SeatHoldRepository holds;

    @Test
    void rejectsDuplicateSeatsBeforeAttemptingToPersistHold() {
        SeatHoldService service = new SeatHoldService(holds);
        Showtime show = showtime();
        Seat availableSeat = new Seat("A1", "A", 1, "Normal", "available", BigDecimal.valueOf(200));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.createHold(new BookingHoldRequest(show.id(), List.of("A1", "a1")),
                        "user-id", show, List.of(availableSeat)));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(holds, never()).create(any(), any(), any(), any(), any());
    }

    @Test
    void excludesExpiredHoldsWhenResolvingSeatsForConfirmation() {
        SeatHoldService service = new SeatHoldService(holds);
        when(holds.seatsForActiveHold(any(), eq("user-id"), any())).thenReturn(List.of());

        Set<String> heldSeats = service.seatsForActiveHold("hold-token", "user-id");

        assertTrue(heldSeats.isEmpty());
        verify(holds).seatsForActiveHold(any(), eq("user-id"),
                org.mockito.ArgumentMatchers.argThat(cutoff -> !cutoff.isAfter(Instant.now())));
    }

    private static Showtime showtime() {
        return new Showtime("show-id", "Cinema", "Address", "2D", LocalDate.now(),
                "10:00 AM", BigDecimal.valueOf(200), "Available");
    }
}
