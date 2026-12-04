package com.cartify.controllers;

import com.cartify.dto.Requests.*;
import com.cartify.services.CouponService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/coupons")
@SecurityRequirement(name = "bearerAuth")
public class CouponController {
    private final CouponService service;

    public CouponController(CouponService service) { this.service = service; }

    @PostMapping("/validate")
    public Map<String, Object> quote(@Valid @RequestBody CouponQuote input) { return service.quote(input); }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> all() { return service.list(); }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(@Valid @RequestBody CouponInput input) { return service.save(null, input); }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> update(@PathVariable UUID id, @Valid @RequestBody CouponInput input) {
        return service.save(id, input);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> delete(@PathVariable UUID id) {
        service.delete(id);
        return Map.of("message", "Coupon deleted");
    }
}
