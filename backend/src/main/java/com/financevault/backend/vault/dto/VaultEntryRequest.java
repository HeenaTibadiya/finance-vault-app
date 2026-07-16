package com.financevault.backend.vault.dto;

import jakarta.validation.constraints.NotBlank;

public record VaultEntryRequest(
        @NotBlank String siteName,
        String siteUrl,
        @NotBlank String username,
        @NotBlank String password,
        String notes
) {}
