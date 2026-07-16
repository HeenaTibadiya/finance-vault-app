package com.financevault.backend.finance.dto;

import java.math.BigDecimal;

/** month is an ISO yyyy-MM string, e.g. "2026-07". */
public record TrendPointDto(String month, BigDecimal income, BigDecimal expense) {}
