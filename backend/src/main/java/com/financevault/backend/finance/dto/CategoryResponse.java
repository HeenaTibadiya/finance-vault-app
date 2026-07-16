package com.financevault.backend.finance.dto;

import com.financevault.backend.finance.TransactionType;

import java.math.BigDecimal;
import java.util.UUID;

public record CategoryResponse(UUID id, String name, TransactionType type, String icon, BigDecimal monthlyBudget) {}
