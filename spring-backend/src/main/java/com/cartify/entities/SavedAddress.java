package com.cartify.entities;

import jakarta.persistence.*;

@Entity
@Table(name = "saved_addresses")
public class SavedAddress extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    public Account account;

    @Embedded
    public Address address;
}
