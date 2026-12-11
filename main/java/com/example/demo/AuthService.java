package com.example.demo;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {
    private static final int HASH_ITERATIONS = 210_000;
    private static final int HASH_BITS = 256;
    private static final int SESSION_HOURS = 12;
    private static final SecureRandom RANDOM = new SecureRandom();
    private final JdbcTemplate jdbc;

    public AuthService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional
    public AuthSessionResponse register(String nameValue, String emailValue, String password) {
        String name = nameValue == null ? "" : nameValue.trim();
        String email = normalizeEmail(emailValue);
        if (name.length() < 2 || name.length() > 80) throw bad("Enter a name between 2 and 80 characters.");
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) throw bad("Enter a valid email address.");
        if (password == null || password.length() < 10 || password.length() > 72) {
            throw bad("Choose a password between 10 and 72 characters.");
        }
        String id = UUID.randomUUID().toString();
        try {
            jdbc.update("INSERT INTO account_users (id,full_name,email,password_hash,role,created_at) VALUES (?,?,?,?,?,?)",
                    id, name, email, hashPassword(password), "CUSTOMER", Timestamp.from(Instant.now()));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        return createSession(principal(id, name, email, "CUSTOMER"));
    }

    @Transactional
    public AuthSessionResponse login(String emailValue, String password) {
        String email = normalizeEmail(emailValue);
        var accounts = jdbc.query("SELECT id,full_name,email,password_hash,role FROM account_users WHERE email=?",
                (rs, row) -> new StoredAccount(rs.getString("id"), rs.getString("full_name"),
                        rs.getString("email"), rs.getString("password_hash"), rs.getString("role")), email);
        if (accounts.isEmpty() || !verifyPassword(password, accounts.getFirst().passwordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
        StoredAccount account = accounts.getFirst();
        return createSession(principal(account.id(), account.name(), account.email(), account.role()));
    }

    @Transactional(readOnly = true)
    public AccountPrincipal authenticate(String authorization) {
        String token = authorization != null && authorization.startsWith("Bearer ")
                ? authorization.substring(7).trim() : "";
        if (token.length() < 40 || token.length() > 100) throw unauthorized();
        String tokenHash = digest(token);
        var accounts = jdbc.query("SELECT u.id,u.full_name,u.email,u.role FROM auth_sessions s " +
                        "JOIN account_users u ON u.id=s.user_id WHERE s.token_hash=? AND s.expires_at>?",
                (rs, row) -> principal(rs.getString("id"), rs.getString("full_name"),
                        rs.getString("email"), rs.getString("role")), tokenHash, Timestamp.from(Instant.now()));
        if (accounts.isEmpty()) throw unauthorized();
        return accounts.getFirst();
    }

    public AccountPrincipal requireAdmin(String authorization) {
        AccountPrincipal principal = authenticate(authorization);
        if (!"ADMIN".equals(principal.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator access required.");
        }
        return principal;
    }

    @Transactional
    public void logout(String authorization) {
        String token = authorization != null && authorization.startsWith("Bearer ")
                ? authorization.substring(7).trim() : "";
        if (token.length() >= 40 && token.length() <= 100) {
            jdbc.update("DELETE FROM auth_sessions WHERE token_hash=?", digest(token));
        }
    }

    @Transactional
    public void attachBooking(String userId, String confirmationCode) {
        jdbc.update("INSERT INTO user_bookings (user_id,confirmation_code) VALUES (?,?)", userId, confirmationCode);
    }

    private AuthSessionResponse createSession(AccountPrincipal principal) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now = Instant.now();
        jdbc.update("INSERT INTO auth_sessions (token_hash,user_id,expires_at,created_at) VALUES (?,?,?,?)",
                digest(token), principal.id(), Timestamp.from(now.plus(SESSION_HOURS, ChronoUnit.HOURS)), Timestamp.from(now));
        jdbc.update("DELETE FROM auth_sessions WHERE expires_at<=?", Timestamp.from(now));
        return new AuthSessionResponse(token, principal);
    }

    private static String hashPassword(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] hash = derive(password.toCharArray(), salt, HASH_ITERATIONS);
        return "pbkdf2-sha256$" + HASH_ITERATIONS + "$" + Base64.getEncoder().encodeToString(salt)
                + "$" + Base64.getEncoder().encodeToString(hash);
    }

    private static boolean verifyPassword(String password, String stored) {
        try {
            if (password == null || stored == null) return false;
            String[] parts = stored.split("\\$", -1);
            if (parts.length != 4 || !"pbkdf2-sha256".equals(parts[0])) return false;
            int iterations = Integer.parseInt(parts[1]);
            if (iterations < 100_000 || iterations > 1_000_000) return false;
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            return MessageDigest.isEqual(expected, derive(password.toCharArray(), salt, iterations));
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static byte[] derive(char[] password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, HASH_BITS);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        catch (Exception e) { throw new IllegalStateException("Password hashing is unavailable.", e); }
        finally { spec.clearPassword(); }
    }

    private static String digest(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(hash);
        } catch (Exception e) { throw new IllegalStateException("Session hashing is unavailable.", e); }
    }

    private static String normalizeEmail(String email) { return email == null ? "" : email.trim().toLowerCase(Locale.ROOT); }
    private static AccountPrincipal principal(String id, String name, String email, String role) {
        return new AccountPrincipal(id, name, email, role);
    }
    private static ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue.");
    }
    private record StoredAccount(String id, String name, String email, String passwordHash, String role) { }
}
