package com.cartify.entities;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
public class OrderItem extends BaseEntity {
    @ManyToOne(optional = false) public Purchase purchase;
    @ManyToOne(optional = false) public Product product;
    public String name;
    public String image;
    public BigDecimal price;
    public int quantity;
}
