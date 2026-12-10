package com.cartify.repositories;

import com.cartify.entities.SavedAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SavedAddressRepository extends JpaRepository<SavedAddress, UUID> {
    List<SavedAddress> findByAccountIdOrderByCreatedAtAsc(UUID account);
    Optional<SavedAddress> findByIdAndAccountId(UUID id, UUID account);
    long countByAccountId(UUID account);
}
