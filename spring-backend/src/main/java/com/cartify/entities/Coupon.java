package com.cartify.entities;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "coupons")
public class Coupon extends BaseEntity {
    public String code;
    public String discountType = "percentage";
    public BigDecimal discountValue;
    public BigDecimal minOrderAmount = BigDecimal.ZERO;
    public Instant expiresAt;
    public boolean active = true;
    public Integer usageLimit;
    public int timesUsed;
}
