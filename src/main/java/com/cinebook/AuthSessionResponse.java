package com.cinebook;

public record AuthSessionResponse(String token, AccountPrincipal user) { }
