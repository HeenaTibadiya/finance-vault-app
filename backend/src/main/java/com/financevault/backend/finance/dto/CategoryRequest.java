package com.financevault.backend.finance.dto;

import com.financevault.backend.finance.TransactionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CategoryRequest(
        @NotBlank String name,
        @NotNull TransactionType type,
        String icon,
        BigDecimal monthlyBudget
) {}
