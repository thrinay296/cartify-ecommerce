package com.cartify.entities;

import jakarta.persistence.*;

@Entity
@Table(name = "cart_items")
public class CartItem extends BaseEntity {
    @ManyToOne(optional = false) public Account account;
    @ManyToOne(optional = false) public Product product;
    public int quantity;
}
