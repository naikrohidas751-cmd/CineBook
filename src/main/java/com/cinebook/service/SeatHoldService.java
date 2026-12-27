package com.cinebook.service;

import com.cinebook.BookingHoldRequest;
import com.cinebook.BookingHoldResponse;
import com.cinebook.Seat;
import com.cinebook.Showtime;
import com.cinebook.repository.SeatHoldRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class SeatHoldService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final SeatHoldRepository holds;

    public SeatHoldService(SeatHoldRepository holds) {
        this.holds = holds;
    }

    @Transactional
    public BookingHoldResponse createHold(BookingHoldRequest request, String userId, Showtime show,
                                          List<Seat> currentInventory) {
        if (request == null || request.seats() == null || request.seats().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose your seats first.");
        }
        if (request.seats().size() > 10) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You can hold up to 10 seats.");
        }
        List<String> selected = request.seats().stream()
                .map(id -> id == null ? "" : id.trim().toUpperCase(Locale.ROOT)).distinct().toList();
        if (selected.size() != request.seats().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A seat was selected more than once.");
        }
        Map<String, Seat> inventory = new LinkedHashMap<>();
        currentInventory.forEach(seat -> inventory.put(seat.id(), seat));
        for (String seatId : selected) {
            Seat seat = inventory.get(seatId);
            if (seat == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid seat: " + seatId);
            if (!"available".equals(seat.status())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Seat " + seatId + " is no longer available.");
            }
        }

        byte[] random = new byte[32];
        RANDOM.nextBytes(random);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        Instant expiresAt = Instant.now().plusSeconds(8 * 60L);
        try {
            holds.create(show.id(), selected, sha256(token), userId, expiresAt);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A seat was just selected by another customer. Please choose again.");
        }
        return new BookingHoldResponse(token, show.id(), selected, expiresAt);
    }

    public Set<String> activeHeldSeats(String showtimeId) {
        return new HashSet<>(holds.activeHeldSeats(showtimeId, Instant.now()));
    }

    public Set<String> bookedSeats(String showtimeId) {
        return new HashSet<>(holds.bookedSeats(showtimeId));
    }

    public Set<String> seatsForActiveHold(String token, String userId) {
        if (token == null || token.isBlank()) return Set.of();
        return new HashSet<>(holds.seatsForActiveHold(sha256(token.trim()), userId, Instant.now()));
    }

    @Transactional
    public void releaseHold(String token, String userId) {
        if (token == null || token.length() < 40 || token.length() > 100) return;
        holds.release(sha256(token), userId);
    }

    @Transactional
    public void releaseForUser(String userId, String showtimeId) {
        holds.releaseForUser(userId, showtimeId);
    }

    @Transactional
    public void expireSeatHolds() {
        holds.deleteExpired(Instant.now());
    }

    private static String sha256(String value) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Secure booking hold could not be created.", ex);
        }
    }
}
