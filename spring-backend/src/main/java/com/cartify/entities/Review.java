package com.cartify.entities;

import jakarta.persistence.*;

@Entity
@Table(name = "reviews")
public class Review extends BaseEntity {
    @ManyToOne(optional = false) public Product product;
    @ManyToOne(optional = false) public Account account;
    public int rating;
    public String comment;
}
