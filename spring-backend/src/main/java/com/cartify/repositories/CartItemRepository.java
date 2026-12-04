package com.cartify.repositories;

import com.cartify.entities.CartItem;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface CartItemRepository extends JpaRepository<CartItem, UUID> {
    List<CartItem> findByAccountIdOrderByCreatedAtAsc(UUID account);

    @Modifying
    @Query("delete from CartItem i where i.account.id = :account")
    void clear(UUID account);
}
