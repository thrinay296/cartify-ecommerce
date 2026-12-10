package com.cartify.entities;

import jakarta.persistence.*;

@Entity
@Table(name = "categories")
public class Category extends BaseEntity {
    public String name;
    public String slug;
    public String description = "";
    public String image = "";
}
