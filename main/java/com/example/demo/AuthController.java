package com.example.demo;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) { this.authService = authService; }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthSessionResponse register(@RequestBody RegistrationRequest request) {
        if (request == null) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, "Registration details are required.");
        return authService.register(request.name(), request.email(), request.password());
    }

    @PostMapping("/login")
    public AuthSessionResponse login(@RequestBody LoginRequest request) {
        if (request == null) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, "Login details are required.");
        return authService.login(request.email(), request.password());
    }

    @GetMapping("/me")
    public AccountPrincipal me(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return authService.authenticate(authorization);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        authService.logout(authorization);
    }

    public record RegistrationRequest(String name, String email, String password) { }
    public record LoginRequest(String email, String password) { }
}
