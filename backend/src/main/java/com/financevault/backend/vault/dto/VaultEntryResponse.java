package com.financevault.backend.vault.dto;

import java.time.Instant;
import java.util.UUID;

public record VaultEntryResponse(
        UUID id,
        String siteName,
        String siteUrl,
        String username,
        String password,
        String notes,
        Instant updatedAt
) {}
