package com.cartify.repositories;

import com.cartify.entities.Coupon;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.*;

public interface CouponRepository extends JpaRepository<Coupon, UUID> {
    List<Coupon> findAllByOrderByCreatedAtDesc();
    Optional<Coupon> findByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Coupon c where c.code = :code")
    Optional<Coupon> lockByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Coupon c where c.id = :id")
    Optional<Coupon> lock(UUID id);
}
