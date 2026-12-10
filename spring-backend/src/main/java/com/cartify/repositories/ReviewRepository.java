package com.cartify.repositories;

import com.cartify.entities.Review;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    List<Review> findByProductIdOrderByCreatedAtDesc(UUID product);
    boolean existsByProductIdAndAccountId(UUID product, UUID account);

    @Query("select coalesce(sum(r.rating), 0) from Review r where r.product.id = :product")
    long ratingTotal(UUID product);
    long countByProductId(UUID product);
}
