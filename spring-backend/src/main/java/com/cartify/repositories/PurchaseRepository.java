package com.cartify.repositories;

import com.cartify.entities.Purchase;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.Pageable;

public interface PurchaseRepository extends JpaRepository<Purchase, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Purchase p where p.gatewayOrderId = :reference")
    Optional<Purchase> lockGatewayOrder(String reference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Purchase p where p.gatewayPaymentId = :reference")
    Optional<Purchase> lockGatewayPayment(String reference);

    Optional<Purchase> findByAccountIdAndCheckoutKey(UUID account, UUID checkoutKey);

    List<Purchase> findByAccountIdOrderByCreatedAtDesc(UUID account);
    List<Purchase> findAllByOrderByCreatedAtDesc();

    @Query("""
            select p.id from Purchase p
            where p.status = 'pending' and p.paymentMethod <> 'cod'
              and p.paymentStatus = 'pending' and p.gatewayOrderId is null
              and p.createdAt < :cutoff
            order by p.createdAt, p.id
            """)
    List<UUID> findUnstartedReservations(Instant cutoff, Pageable limit);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Purchase p where p.id = :id")
    Optional<Purchase> lock(UUID id);
}
