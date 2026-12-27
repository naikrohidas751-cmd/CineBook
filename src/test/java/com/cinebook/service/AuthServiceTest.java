package com.cinebook.service;

import com.cinebook.AccountPrincipal;
import com.cinebook.StoredAccount;
import com.cinebook.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private AccountRepository accounts;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;

    @Test
    void loginAuthenticatesCredentialsAndIssuesRevocableJwt() {
        StoredAccount account = new StoredAccount("account-id", "Cinema Fan", "fan@example.test",
                "stored-hash", "CUSTOMER");
        when(accounts.findByEmail("fan@example.test")).thenReturn(Optional.of(account));
        when(jwtService.issue(any(AccountPrincipal.class), any(Instant.class))).thenReturn("signed.jwt.token");
        when(jwtService.tokenHash("signed.jwt.token")).thenReturn("token-hash");
        AuthService service = service();

        var response = service.login(" FAN@example.test ", "correct-password");

        assertEquals("signed.jwt.token", response.token());
        assertEquals(account.principal(), response.user());
        verify(authenticationManager).authenticate(any(Authentication.class));
        verify(accounts).createSession(eq("token-hash"), eq("account-id"), any(Instant.class), any(Instant.class));
    }

    @Test
    void loginReturnsUnauthorizedForRejectedCredentials() {
        doThrow(new BadCredentialsException("Bad credentials"))
                .when(authenticationManager).authenticate(any(Authentication.class));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service().login("fan@example.test", "wrong-password"));

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
    }

    private AuthService service() {
        return new AuthService(accounts, passwordEncoder, authenticationManager, jwtService);
    }
}
