package com.cartify.controllers;

import com.cartify.dto.Requests.*;
import com.cartify.services.AccountService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AccountService service;

    public AuthController(AccountService service) { this.service = service; }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> register(@Valid @RequestBody Registration input) { return service.register(input); }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody Login input) { return service.login(input); }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public Map<String, Object> me(@AuthenticationPrincipal UUID account) { return service.profile(account); }

    @PutMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public Map<String, Object> updateProfile(@AuthenticationPrincipal UUID account,
                                             @Valid @RequestBody Profile input) {
        return service.updateProfile(account, input);
    }
}
