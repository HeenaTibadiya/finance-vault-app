package com.financevault.backend.finance.dto;

import com.financevault.backend.finance.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionResponse(
        UUID id,
        UUID categoryId,
        String categoryName,
        String categoryIcon,
        TransactionType type,
        BigDecimal amount,
        String description,
        LocalDate occurredAt
) {}
