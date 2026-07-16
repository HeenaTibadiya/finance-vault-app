package com.financevault.backend.finance.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record CategoryUpdateRequest(
        @NotBlank String name,
        String icon,
        BigDecimal monthlyBudget
) {}
