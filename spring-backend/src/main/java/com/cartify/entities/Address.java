package com.cartify.entities;

import jakarta.persistence.Embeddable;

@Embeddable
public record Address(String fullName, String phone, String line1, String line2,
                      String city, String state, String postalCode, String country) {}
