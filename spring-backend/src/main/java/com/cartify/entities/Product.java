package com.cartify.entities;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.ArrayList;

@Entity
@Table(name = "products")
public class Product extends BaseEntity {
    public String name;
    public String description = "";
    public BigDecimal price;
    public BigDecimal compareAtPrice;
    @ManyToOne(optional = false) public Category category;
    @ElementCollection
    @CollectionTable(name = "product_images", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position")
    @Column(name = "image")
    public List<String> images = new ArrayList<>();
    public int stock;
    public BigDecimal rating = BigDecimal.ZERO;
    public long numReviews;
    public boolean featured;
    public boolean active = true;
}
