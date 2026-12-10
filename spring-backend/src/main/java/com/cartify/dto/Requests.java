package com.cartify.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class Requests {
    private Requests() {}

    public record Registration(@NotBlank @Size(max = 120) String name,
                               @NotBlank @Email @Size(max = 254) String email,
                               @NotBlank @Size(min = 6, max = 72) String password) {}
    public record Login(@NotBlank @Email @Size(max = 254) String email,
                        @NotBlank @Size(max = 72) String password) {}
    public record Profile(@NotBlank @Size(max = 120) String name) {}
    public record CategoryInput(@Size(min = 1, max = 120) String name,
                                @Size(max = 4000) String description, @Size(max = 2048) String image) {}
    public record ProductInput(@Size(min = 1, max = 200) String name,
                               @Size(max = 10000) String description,
                               @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal price,
                               @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal compareAtPrice,
                               UUID category, @Size(max = 20) List<@NotBlank @Size(max = 2048) String> images,
                               @PositiveOrZero Integer stock, Boolean isFeatured, Boolean isActive) {}
    public record Line(@NotNull UUID product, @Min(1) @Max(1000) int quantity) {}
    public record Cart(@NotNull @Size(max = 100) List<@NotNull @Valid Line> items) {}
    public record Shipping(@NotBlank @Size(max = 120) String fullName,
                           @NotBlank @Size(max = 40) String phone,
                           @NotBlank @Size(max = 250) String line1, @Size(max = 250) String line2,
                           @NotBlank @Size(max = 120) String city, @NotBlank @Size(max = 120) String state,
                           @NotBlank @Size(max = 30) String postalCode, @NotBlank @Size(max = 120) String country) {}
    public record Checkout(@NotEmpty @Size(max = 100) List<@NotNull @Valid Line> items,
                           @Valid @NotNull Shipping shippingAddress,
                           @Pattern(regexp = "cod|card|upi") String paymentMethod,
                           @Size(max = 64) String couponCode) {}
    public record Status(@NotBlank @Size(max = 30) String status, @Size(max = 1000) String note) {}
    public record ReturnInput(@NotNull UUID order, @NotNull UUID orderItemId,
                              @NotBlank @Size(max = 200) String reason, @Size(max = 2000) String comment) {}
    public record ReviewInput(@NotNull UUID product, @Min(1) @Max(5) int rating,
                              @Size(max = 3000) String comment) {}
    public record CouponInput(@Pattern(regexp = "[A-Za-z0-9_-]{1,64}") String code,
                              @Pattern(regexp = "flat|percentage") String discountType,
                              @Positive @Digits(integer = 10, fraction = 2) BigDecimal discountValue,
                              @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal minOrderAmount,
                              Instant expiresAt, Boolean isActive, @Positive Integer usageLimit) {}
    public record CouponQuote(@NotBlank @Size(max = 64) String code,
                              @NotNull @PositiveOrZero @Digits(integer = 15, fraction = 2) BigDecimal orderTotal) {}
}
