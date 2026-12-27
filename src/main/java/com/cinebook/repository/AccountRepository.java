package com.cinebook.repository;

import com.cinebook.AccountPrincipal;
import com.cinebook.StoredAccount;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public class AccountRepository {
    private final JdbcTemplate jdbc;

    public AccountRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void create(String id, String name, String email, String passwordHash, Instant createdAt) {
        jdbc.update("INSERT INTO account_users (id,full_name,email,password_hash,role,created_at) VALUES (?,?,?,?,?,?)",
                id, name, email, passwordHash, "CUSTOMER", Timestamp.from(createdAt));
    }

    public Optional<StoredAccount> findByEmail(String email) {
        List<StoredAccount> accounts = jdbc.query(
                "SELECT id,full_name,email,password_hash,role FROM account_users WHERE email=?",
                (rs, row) -> new StoredAccount(rs.getString("id"), rs.getString("full_name"),
                        rs.getString("email"), rs.getString("password_hash"), rs.getString("role")), email);
        return accounts.stream().findFirst();
    }

    public Optional<StoredAccount> findActiveSession(String tokenHash, Instant now) {
        List<StoredAccount> accounts = jdbc.query("SELECT u.id,u.full_name,u.email,u.password_hash,u.role " +
                        "FROM auth_sessions s JOIN account_users u ON u.id=s.user_id " +
                        "WHERE s.token_hash=? AND s.expires_at>?",
                (rs, row) -> new StoredAccount(rs.getString("id"), rs.getString("full_name"),
                        rs.getString("email"), rs.getString("password_hash"), rs.getString("role")),
                tokenHash, Timestamp.from(now));
        return accounts.stream().findFirst();
    }

    public void createSession(String tokenHash, String userId, Instant expiresAt, Instant createdAt) {
        jdbc.update("INSERT INTO auth_sessions (token_hash,user_id,expires_at,created_at) VALUES (?,?,?,?)",
                tokenHash, userId, Timestamp.from(expiresAt), Timestamp.from(createdAt));
    }

    public void deleteExpiredSessions(Instant now) {
        jdbc.update("DELETE FROM auth_sessions WHERE expires_at<=?", Timestamp.from(now));
    }

    public void revokeSession(String tokenHash) {
        jdbc.update("DELETE FROM auth_sessions WHERE token_hash=?", tokenHash);
    }

    public Optional<AccountPrincipal> findPrincipalForSession(String tokenHash, Instant now) {
        return findActiveSession(tokenHash, now).map(StoredAccount::principal);
    }
}
