package com.cartify.controllers;

import com.cartify.dto.Requests.*;
import com.cartify.services.ReturnService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/returns")
@SecurityRequirement(name = "bearerAuth")
public class ReturnController {
    private final ReturnService service;

    public ReturnController(ReturnService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> request(@AuthenticationPrincipal UUID account, @Valid @RequestBody ReturnInput input) {
        return service.request(account, input);
    }

    @GetMapping("/mine")
    public List<Map<String, Object>> mine(@AuthenticationPrincipal UUID account) { return service.mine(account); }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> all(@RequestParam(defaultValue = "") String status) { return service.all(status); }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> status(@PathVariable UUID id, @Valid @RequestBody Status input) {
        return service.transition(id, input.status());
    }
}
