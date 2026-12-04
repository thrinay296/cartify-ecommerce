package com.cartify.services;

import com.cartify.dto.Requests.CouponQuote;
import com.cartify.entities.Coupon;
import com.cartify.exceptions.ApiException;
import com.cartify.repositories.CouponRepository;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CouponServiceTest {
    private final CouponRepository repository = mock(CouponRepository.class);
    private final CouponService service = new CouponService(repository);

    @Test
    void roundsPercentageToCentsAndNormalizesCode() {
        Coupon coupon = coupon("percentage", "12.50");
        when(repository.findByCode("SAVE")).thenReturn(Optional.of(coupon));

        assertEquals(new BigDecimal("1.25"), service.quote(new CouponQuote(" save ", new BigDecimal("9.99")))
                .get("discountAmount"));
        assertEquals(0, coupon.timesUsed);
        verify(repository, never()).lockByCode(any());
    }

    @Test
    void redeemCapsFlatDiscountAtSubtotalAndIncrementsUsage() {
        Coupon coupon = coupon("flat", "20.00");
        when(repository.lockByCode("SAVE")).thenReturn(Optional.of(coupon));

        assertEquals(new BigDecimal("7.00"), service.redeem("SAVE", new BigDecimal("7.00")).amount());
        assertEquals(1, coupon.timesUsed);
    }

    @Test
    void rejectsExpiredAndExhaustedCoupons() {
        Coupon coupon = coupon("flat", "5.00");
        when(repository.lockByCode("SAVE")).thenReturn(Optional.of(coupon));
        coupon.expiresAt = Instant.EPOCH;
        assertEquals(400, assertThrows(ApiException.class, () -> service.redeem("SAVE", BigDecimal.TEN)).status().value());
        coupon.expiresAt = null;
        coupon.usageLimit = 1;
        coupon.timesUsed = 1;
        assertEquals(409, assertThrows(ApiException.class, () -> service.redeem("SAVE", BigDecimal.TEN)).status().value());
        assertEquals(1, coupon.timesUsed);
    }

    private Coupon coupon(String type, String value) {
        Coupon coupon = new Coupon();
        coupon.code = "SAVE";
        coupon.discountType = type;
        coupon.discountValue = new BigDecimal(value);
        return coupon;
    }
}
