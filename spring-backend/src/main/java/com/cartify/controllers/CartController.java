package com.cartify.controllers;

import com.cartify.dto.Requests.*;
import com.cartify.services.CartService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/cart")
@SecurityRequirement(name = "bearerAuth")
public class CartController {
    private final CartService service;

    public CartController(CartService service) { this.service = service; }

    @GetMapping
    public Map<String, Object> get(@AuthenticationPrincipal UUID account) { return service.get(account); }

    @PutMapping
    public Map<String, Object> replace(@AuthenticationPrincipal UUID account, @Valid @RequestBody Cart input) {
        return service.replace(account, input.items());
    }

    @DeleteMapping
    public Map<String, String> clear(@AuthenticationPrincipal UUID account) {
        service.clear(account);
        return Map.of("message", "Cart cleared");
    }
}
