package com.cartify.repositories;

import com.cartify.entities.Category;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
    List<Category> findAllByOrderByNameAsc();

    @Query("""
            select c from Category c
            where exists (select 1 from Product p where p.category = c and p.active = true)
            order by c.name
            """)
    List<Category> findWithActiveProducts();
}
