package com.cartify.entities;

import jakarta.persistence.*;

@Entity
@Table(name = "stock_logs")
public class StockLog extends BaseEntity {
    @ManyToOne(optional = false) public Product product;
    public int quantityChange;
    public String reason;
}
