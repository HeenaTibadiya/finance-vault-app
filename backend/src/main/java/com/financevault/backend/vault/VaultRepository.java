package com.financevault.backend.vault;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VaultRepository extends JpaRepository<VaultEntry, UUID> {

    List<VaultEntry> findByUserIdOrderBySiteNameAsc(UUID userId);

    Optional<VaultEntry> findByIdAndUserId(UUID id, UUID userId);

    long countByUserId(UUID userId);

    void deleteByIdAndUserId(UUID id, UUID userId);
}
