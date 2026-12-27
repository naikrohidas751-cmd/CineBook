package com.cinebook.service;

import com.cinebook.StoredAccount;
import com.cinebook.repository.AccountRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AccountUserDetailsService implements UserDetailsService {
    private final AccountRepository accounts;

    public AccountUserDetailsService(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        StoredAccount account = accounts.findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("Account was not found."));
        return User.withUsername(account.email())
                .password(account.passwordHash())
                .authorities("ROLE_" + account.role())
                .build();
    }
}
