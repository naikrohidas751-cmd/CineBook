package com.cinebook.service;

import com.cinebook.AccountPrincipal;
import com.cinebook.repository.AccountRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final AccountRepository accounts;

    public JwtAuthenticationFilter(JwtService jwtService, AccountRepository accounts) {
        this.jwtService = jwtService;
        this.accounts = accounts;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            SecurityContextHolder.clearContext();
            authenticate(header.substring(7).trim());
        }
        chain.doFilter(request, response);
    }

    private void authenticate(String token) {
        if (token.isBlank()) return;
        try {
            Claims claims = jwtService.parse(token).getPayload();
            accounts.findPrincipalForSession(jwtService.tokenHash(token), Instant.now())
                    .filter(account -> account.id().equals(claims.getSubject()))
                    .ifPresent(account -> {
                        var authentication = new UsernamePasswordAuthenticationToken(account, token,
                                List.of(new SimpleGrantedAuthority("ROLE_" + account.role())));
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    });
        } catch (io.jsonwebtoken.JwtException | IllegalArgumentException ignored) {
            SecurityContextHolder.clearContext();
        }
    }
}
