package com.cinebook.controller;

import com.cinebook.*;
import com.cinebook.service.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) { this.authService = authService; }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthSessionResponse register(@Valid @RequestBody RegistrationRequest request) {
        return authService.register(request.name(), request.email(), request.password());
    }

    @PostMapping("/login")
    public AuthSessionResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request.email(), request.password());
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public AccountPrincipal me(@AuthenticationPrincipal AccountPrincipal account) {
        return account;
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    public void logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        authService.logout(authorization);
    }

    public record RegistrationRequest(@NotBlank @Size(min = 2, max = 80) String name,
                                      @NotBlank @Email @Size(max = 254) String email,
                                      @NotBlank @Size(min = 10, max = 72) String password) { }
    public record LoginRequest(@NotBlank @Email @Size(max = 254) String email,
                              @NotBlank @Size(max = 72) String password) { }
}
