package com.cinebook.service;

import com.cinebook.*;
import com.cinebook.repository.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class AdminRoleBootstrapper implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminRoleBootstrapper.class);
    private final JdbcTemplate jdbc;
    private final String adminEmail;

    public AdminRoleBootstrapper(JdbcTemplate jdbc,
                                @Value("${cinebook.admin.email:}") String adminEmail) {
        this.jdbc = jdbc;
        this.adminEmail = adminEmail == null ? "" : adminEmail.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminEmail.isBlank()) return;
        int promoted = jdbc.update("UPDATE account_users SET role='ADMIN' WHERE email=?", adminEmail);
        if (promoted == 0) log.warn("CINEBOOK_ADMIN_EMAIL has no registered account yet; sign up with that email, then restart the app.");
        else log.info("Administrator role enabled for the configured CineBook account.");
    }
}
