package com.financevault.backend.finance.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryResponse(
        BigDecimal totalBalance,
        BigDecimal spentThisMonth,
        BigDecimal budgetLeft,
        long vaultItemCount,
        List<CategorySpendDto> categorySpend,
        List<TransactionResponse> recentTransactions
) {}
