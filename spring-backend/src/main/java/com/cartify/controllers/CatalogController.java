package com.cartify.controllers;

import com.cartify.dto.Requests.*;
import com.cartify.services.CatalogService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import static com.cartify.security.Authorities.admin;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api")
public class CatalogController {
    private final CatalogService service;

    public CatalogController(CatalogService service) { this.service = service; }

    @GetMapping("/health")
    public Map<String, String> health() { return Map.of("status", "ok", "message", "Cartify API is running"); }

    @GetMapping("/products")
    public Map<String, Object> products(@RequestParam(required = false) UUID category,
            @RequestParam(required = false) String search, @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice, @RequestParam(defaultValue = "") String sort,
            @RequestParam(defaultValue = "false") boolean featured, @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int limit) {
        return service.browse(category, search, minPrice, maxPrice, sort, featured, page, limit, false);
    }

    @GetMapping("/admin/products")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    public Map<String, Object> adminProducts(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "100") int limit) {
        return service.browse(null, null, null, null, "", false, page, limit, true);
    }

    @GetMapping("/products/{id}")
    public Map<String, Object> product(@PathVariable UUID id) { return service.product(id); }

    @PostMapping("/products")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createProduct(@Valid @RequestBody ProductInput input) {
        return service.saveProduct(null, input);
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    public Map<String, Object> updateProduct(@PathVariable UUID id, @Valid @RequestBody ProductInput input) {
        return service.saveProduct(id, input);
    }

    @DeleteMapping("/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    public Map<String, String> deactivateProduct(@PathVariable UUID id) {
        service.deactivate(id);
        return Map.of("message", "Product deactivated");
    }

    @GetMapping("/products/{id}/stock-log")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    public List<Map<String, Object>> stockLog(@PathVariable UUID id) { return service.stockLog(id); }

    @GetMapping("/categories")
    public List<Map<String, Object>> categories(@RequestParam(defaultValue = "false") boolean withActiveProducts) {
        return service.categories(withActiveProducts);
    }

    @PostMapping("/categories")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createCategory(@Valid @RequestBody CategoryInput input) {
        return service.saveCategory(null, input);
    }

    @PutMapping("/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    public Map<String, Object> updateCategory(@PathVariable UUID id, @Valid @RequestBody CategoryInput input) {
        return service.saveCategory(id, input);
    }

    @DeleteMapping("/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    public Map<String, String> deleteCategory(@PathVariable UUID id) {
        service.deleteCategory(id);
        return Map.of("message", "Category deleted");
    }

    @GetMapping("/reviews/product/{id}")
    public List<Map<String, Object>> reviews(@PathVariable UUID id) { return service.reviews(id); }

    @PostMapping("/reviews")
    @SecurityRequirement(name = "bearerAuth")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> review(@AuthenticationPrincipal UUID account, @Valid @RequestBody ReviewInput input) {
        return service.createReview(account, input);
    }

    @DeleteMapping("/reviews/{id}")
    @SecurityRequirement(name = "bearerAuth")
    public Map<String, String> deleteReview(@PathVariable UUID id, @AuthenticationPrincipal UUID account,
                                           Authentication authentication) {
        service.deleteReview(id, account, admin(authentication));
        return Map.of("message", "Review deleted");
    }
}
