package com.cartify.repositories;

import com.cartify.entities.Purchase;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.*;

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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Purchase p where p.id = :id")
    Optional<Purchase> lock(UUID id);
}
