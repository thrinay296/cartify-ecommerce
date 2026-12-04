package com.cartify.controllers;

import com.cartify.services.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
class PaymentController {
    private final PaymentService payments;
    PaymentController(PaymentService payments) { this.payments = payments; }

    record Confirmation(@jakarta.validation.constraints.NotBlank @Pattern(regexp = "pay_[A-Za-z0-9]{1,100}") String paymentId,
                        @jakarta.validation.constraints.NotBlank @Pattern(regexp = "[A-Fa-f0-9]{64}") String signature) {}

    @GetMapping("/options")
    Map<String, Boolean> options() { return Map.of("online", payments.enabled()); }

    @PostMapping("/{id}/start")
    Map<String, Object> start(@PathVariable UUID id, @AuthenticationPrincipal UUID account) {
        return payments.start(id, account);
    }

    @PostMapping("/{id}/confirm")
    Map<String, String> confirm(@PathVariable UUID id, @AuthenticationPrincipal UUID account, @Valid @RequestBody Confirmation input) {
        return payments.confirm(id, account, input.paymentId(), input.signature());
    }

    @PostMapping("/{id}/refund")
    @PreAuthorize("hasRole('ADMIN')")
    Map<String, String> refund(@PathVariable UUID id) { return payments.refund(id); }

    @PostMapping("/webhook")
    ResponseEntity<Void> webhook(@RequestHeader("X-Razorpay-Event-Id") String event,
            @RequestHeader("X-Razorpay-Signature") String signature, jakarta.servlet.http.HttpServletRequest request)
            throws java.io.IOException {
        payments.webhook(event, signature, request.getInputStream().readNBytes(131073));
        return ResponseEntity.noContent().build();
    }
}
