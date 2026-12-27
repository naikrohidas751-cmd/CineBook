package com.cinebook.repository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Repository
public class SeatHoldRepository {
    private final JdbcTemplate jdbc;

    public SeatHoldRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void create(String showtimeId, List<String> seats, String tokenHash, String userId, Instant expiresAt) {
        jdbc.batchUpdate("INSERT INTO seat_holds (showtime_id,seat_id,hold_token_hash,user_id,expires_at) VALUES (?,?,?,?,?)",
                seats, seats.size(), (ps, seat) -> {
                    ps.setString(1, showtimeId);
                    ps.setString(2, seat);
                    ps.setString(3, tokenHash);
                    ps.setString(4, userId);
                    ps.setTimestamp(5, Timestamp.from(expiresAt));
                });
        String placeholders = seats.stream().map(ignored -> "?").collect(Collectors.joining(","));
        Integer booked = jdbc.queryForObject("SELECT COUNT(*) FROM reserved_seats WHERE showtime_id=? AND seat_id IN ("
                + placeholders + ")", Integer.class, Stream.concat(Stream.of(showtimeId), seats.stream()).toArray());
        if (booked != null && booked > 0) {
            throw new DataIntegrityViolationException("A seat was booked while it was being held.");
        }
    }

    public List<String> activeHeldSeats(String showtimeId, Instant now) {
        return jdbc.query("SELECT seat_id FROM seat_holds WHERE showtime_id=? AND expires_at>?",
                (rs, row) -> rs.getString(1), showtimeId, Timestamp.from(now));
    }

    public List<String> bookedSeats(String showtimeId) {
        return jdbc.query("SELECT seat_id FROM reserved_seats WHERE showtime_id=?",
                (rs, row) -> rs.getString(1), showtimeId);
    }

    public List<String> seatsForActiveHold(String tokenHash, String userId, Instant now) {
        return jdbc.query("SELECT seat_id FROM seat_holds WHERE hold_token_hash=? AND user_id=? AND expires_at>?",
                (rs, row) -> rs.getString(1), tokenHash, userId, Timestamp.from(now));
    }

    public void release(String tokenHash, String userId) {
        jdbc.update("DELETE FROM seat_holds WHERE hold_token_hash=? AND user_id=?", tokenHash, userId);
    }

    public void releaseForUser(String userId, String showtimeId) {
        jdbc.update("DELETE FROM seat_holds WHERE user_id=? AND showtime_id=?", userId, showtimeId);
    }

    public void deleteExpired(Instant now) {
        jdbc.update("DELETE FROM seat_holds WHERE expires_at<=?", Timestamp.from(now));
    }
}
