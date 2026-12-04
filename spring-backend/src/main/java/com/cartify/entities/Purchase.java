package com.cartify.entities;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.ArrayList;

@Entity
@Table(name = "purchases")
public class Purchase extends BaseEntity {
    @ManyToOne(optional = false) public Account account;
    @Embedded public Address shippingAddress;
    public String couponCode;
    public BigDecimal discountAmount = BigDecimal.ZERO;
    public BigDecimal itemsPrice;
    public BigDecimal shippingPrice;
    public BigDecimal totalPrice;
    public String paymentMethod;
    public java.util.UUID checkoutKey;
    public String paymentStatus = "pending";
    public String gatewayOrderId;
    public String gatewayPaymentId;
    public String gatewayRefundId;
    public String status = "pending";
    @OneToMany(mappedBy = "purchase", cascade = CascadeType.ALL)
    @OrderBy("createdAt, id")
    public List<OrderItem> items = new ArrayList<>();
    @OneToMany(mappedBy = "purchase", cascade = CascadeType.ALL)
    @OrderBy("createdAt, id")
    public List<OrderStatus> history = new ArrayList<>();
}
