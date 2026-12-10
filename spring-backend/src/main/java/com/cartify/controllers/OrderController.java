package com.cartify.controllers;

import com.cartify.dto.Requests.*;
import com.cartify.services.OrderService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import static com.cartify.security.Authorities.admin;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/orders")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {
    private final OrderService service;

    public OrderController(OrderService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> place(@AuthenticationPrincipal UUID account,
            @RequestHeader(value = "Idempotency-Key", required = false) UUID key, @Valid @RequestBody Checkout input) {
        return service.place(account, key, input);
    }

    @GetMapping("/mine")
    public List<Map<String, Object>> mine(@AuthenticationPrincipal UUID account) { return service.mine(account); }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> all() { return service.all(); }

    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable UUID id, @AuthenticationPrincipal UUID account,
                                   Authentication authentication) {
        return service.get(id, account, admin(authentication));
    }

    @PutMapping("/{id}/cancel")
    public Map<String, Object> cancel(@PathVariable UUID id, @AuthenticationPrincipal UUID account) {
        return service.cancel(id, account);
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> status(@PathVariable UUID id, @Valid @RequestBody Status input) {
        return service.transition(id, input);
    }
}
