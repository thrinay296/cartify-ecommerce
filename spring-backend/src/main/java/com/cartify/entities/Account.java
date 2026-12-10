package com.cartify.entities;

import jakarta.persistence.*;

@Entity
@Table(name = "accounts")
public class Account extends BaseEntity {
    @Column(nullable = false) public String name;
    @Column(nullable = false, unique = true) public String email;
    @Column(nullable = false) public String passwordHash;
    @Column(nullable = false) public String role = "customer";
}
