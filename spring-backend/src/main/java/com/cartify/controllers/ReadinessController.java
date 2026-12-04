package com.cartify.controllers;

import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
class ReadinessController {
    private final JdbcTemplate database;
    ReadinessController(JdbcTemplate database) { this.database = database; }

    @GetMapping("/ready")
    ResponseEntity<Map<String, String>> ready() {
        try {
            database.queryForObject("select 1", Integer.class);
            return ResponseEntity.ok(Map.of("status", "ready"));
        } catch (DataAccessException unavailable) {
            return ResponseEntity.status(503).body(Map.of("status", "unavailable"));
        }
    }
}
