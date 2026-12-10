package com.cartify.entities;

import jakarta.persistence.*;

@Entity
@Table(name = "order_statuses")
public class OrderStatus extends BaseEntity {
    @ManyToOne(optional = false) public Purchase purchase;
    public String status;
    public String note;
}
