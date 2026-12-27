package com.cinebook;

public record StoredAccount(String id, String name, String email, String passwordHash, String role) {
    public AccountPrincipal principal() {
        return new AccountPrincipal(id, name, email, role);
    }
}
