package com.cartify.services;

import com.cartify.dto.Requests.*;
import com.cartify.entities.Account;
import com.cartify.exceptions.ApiException;
import com.cartify.repositories.AccountRepository;
import com.cartify.security.JwtTokens;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import static com.cartify.utils.Values.*;

@Service
public class AccountService {
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final JwtTokens tokens;
    private final String dummyHash;

    public AccountService(AccountRepository accounts, PasswordEncoder passwords, JwtTokens tokens) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.tokens = tokens;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public Map<String, Object> register(Registration input) {
        String email = lower(input.email());
        if (accounts.findByEmail(email).isPresent()) throw ApiException.conflict("Email already registered");
        return session(create(required(input.name(), "Name"), email, input.password(), "customer"));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> login(Login input) {
        Account account = accounts.findByEmail(lower(input.email())).orElse(null);
        checkPasswordBytes(input.password());
        if (!passwords.matches(input.password(), account == null ? dummyHash : account.passwordHash) || account == null) {
            throw ApiException.unauthorized();
        }
        return session(account);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> profile(UUID id) {
        return view(accounts.findById(id).orElseThrow(() -> ApiException.missing("Account")));
    }

    @Transactional
    public Map<String, Object> updateProfile(UUID id, Profile input) {
        Account account = accounts.lock(id).orElseThrow(() -> ApiException.missing("Account"));
        account.name = required(input.name(), "Name");
        return view(account);
    }

    @Transactional
    public void bootstrapAdmin(String email, String password) {
        if (email.isBlank() && password.isBlank()) return;
        if (email.isBlank() || !email.matches("[^\\s@]+@[^\\s@]+") || email.length() > 254 || password.length() < 12) {
            throw new IllegalArgumentException("Admin bootstrap requires an email and a password of at least 12 characters");
        }
        var existing = accounts.findByEmail(lower(email));
        if (existing.isPresent()) {
            if (!existing.get().role.equals("admin")) throw new IllegalStateException("Bootstrap email belongs to a customer");
            return;
        }
        create("Cartify Admin", lower(email), password, "admin");
    }

    public static Map<String, Object> view(Account account) {
        return object("_id", account.id, "name", account.name, "email", account.email, "role", account.role);
    }

    private Map<String, Object> session(Account account) {
        var result = view(account);
        result.put("token", tokens.issue(account.id));
        return result;
    }

    private Account create(String name, String email, String password, String role) {
        checkPasswordBytes(password);
        Account account = new Account();
        account.name = name;
        account.email = email;
        account.passwordHash = passwords.encode(password);
        account.role = role;
        return accounts.saveAndFlush(account);
    }

    private void checkPasswordBytes(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) throw ApiException.bad("Password exceeds 72 UTF-8 bytes");
    }
}
