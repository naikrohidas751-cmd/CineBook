package com.cinebook.service;

import com.cinebook.AccountPrincipal;
import com.cinebook.AuthSessionResponse;
import com.cinebook.StoredAccount;
import com.cinebook.repository.AccountRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {
    private static final int SESSION_HOURS = 12;

    private final AccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(AccountRepository accounts, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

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
        StoredAccount account = new StoredAccount(id, name, email, "", "CUSTOMER");
        try {
            accounts.create(id, name, email, passwordEncoder.encode(password), Instant.now());
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        return createSession(account.principal());
    }

    @Transactional
    public AuthSessionResponse login(String emailValue, String password) {
        String email = normalizeEmail(emailValue);
        try {
            authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, password));
        } catch (AuthenticationException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
        StoredAccount account = accounts.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Email or password is incorrect."));
        return createSession(account.principal());
    }

    @Transactional
    public void logout(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) return;
        String token = authorization.substring(7).trim();
        if (token.isBlank() || token.length() > 4096) return;
        jwtService.parse(token);
        accounts.revokeSession(jwtService.tokenHash(token));
    }

    private AuthSessionResponse createSession(AccountPrincipal principal) {
        Instant now = Instant.now();
        String token = jwtService.issue(principal, now);
        accounts.createSession(jwtService.tokenHash(token), principal.id(),
                now.plus(SESSION_HOURS, ChronoUnit.HOURS), now);
        accounts.deleteExpiredSessions(now);
        return new AuthSessionResponse(token, principal);
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
