package com.cartify.services;

import com.cartify.dto.Requests.CouponInput;
import com.cartify.dto.Requests.CouponQuote;
import com.cartify.dto.Views;
import com.cartify.entities.Coupon;
import com.cartify.exceptions.ApiException;
import com.cartify.repositories.CouponRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;
import static com.cartify.utils.Values.*;

@Service
@Transactional(readOnly = true)
public class CouponService {
    public record Applied(String code, BigDecimal amount) {}

    private final CouponRepository coupons;

    public CouponService(CouponRepository coupons) { this.coupons = coupons; }

    public Map<String, Object> quote(CouponQuote request) {
        Coupon coupon = coupons.findByCode(upper(request.code())).orElseThrow(() -> ApiException.missing("Coupon"));
        return object("valid", true, "code", coupon.code, "discountAmount", discount(coupon, request.orderTotal()));
    }

    @Transactional
    public Applied redeem(String code, BigDecimal subtotal) {
        if (code == null || code.isBlank()) return new Applied(null, BigDecimal.ZERO);
        Coupon coupon = coupons.lockByCode(upper(code)).orElseThrow(() -> ApiException.missing("Coupon"));
        BigDecimal amount = discount(coupon, subtotal);
        coupon.timesUsed++;
        return new Applied(coupon.code, amount);
    }

    public List<Map<String, Object>> list() {
        return coupons.findAllByOrderByCreatedAtDesc().stream().map(Views::coupon).toList();
    }

    @Transactional
    public Map<String, Object> save(UUID id, CouponInput input) {
        Coupon value = id == null ? new Coupon() : findLocked(id);
        if (id == null || input.code() != null) value.code = upper(required(input.code(), "Code"));
        if (input.discountType() != null) value.discountType = input.discountType();
        if (input.discountValue() != null) value.discountValue = input.discountValue();
        if (value.discountValue == null || ("percentage".equals(value.discountType)
                && value.discountValue.compareTo(BigDecimal.valueOf(100)) > 0)) {
            throw ApiException.bad("Supply a valid discount value");
        }
        if (input.minOrderAmount() != null) value.minOrderAmount = input.minOrderAmount();
        if (input.isActive() != null) value.active = input.isActive();
        value.expiresAt = input.expiresAt();
        value.usageLimit = input.usageLimit();
        return Views.coupon(coupons.saveAndFlush(value));
    }

    @Transactional
    public void delete(UUID id) { coupons.delete(findLocked(id)); }

    private Coupon findLocked(UUID id) {
        return coupons.lock(id).orElseThrow(() -> ApiException.missing("Coupon"));
    }

    private BigDecimal discount(Coupon coupon, BigDecimal subtotal) {
        if (!coupon.active) throw ApiException.missing("Coupon");
        if (coupon.expiresAt != null && !coupon.expiresAt.isAfter(Instant.now())) throw ApiException.bad("Coupon has expired");
        if (coupon.usageLimit != null && coupon.timesUsed >= coupon.usageLimit) throw ApiException.conflict("Coupon usage limit reached");
        if (subtotal.compareTo(coupon.minOrderAmount) < 0) throw ApiException.bad("Order subtotal is below the coupon minimum");
        BigDecimal amount = "percentage".equals(coupon.discountType)
                ? subtotal.multiply(coupon.discountValue).movePointLeft(2) : coupon.discountValue;
        return amount.min(subtotal).setScale(2, RoundingMode.HALF_UP);
    }
}
