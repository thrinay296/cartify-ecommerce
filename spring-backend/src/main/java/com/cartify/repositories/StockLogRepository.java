package com.cartify.repositories;

import com.cartify.entities.StockLog;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface StockLogRepository extends JpaRepository<StockLog, UUID> {
    List<StockLog> findByProductIdOrderByCreatedAtDesc(UUID product);
}
