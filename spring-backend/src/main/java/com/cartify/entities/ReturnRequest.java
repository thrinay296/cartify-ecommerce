package com.cartify.entities;

import jakarta.persistence.*;

@Entity
@Table(name = "return_requests")
public class ReturnRequest extends BaseEntity {
    @ManyToOne(optional = false) public OrderItem orderItem;
    public String reason;
    public String comment;
    public String status = "pending";
}
