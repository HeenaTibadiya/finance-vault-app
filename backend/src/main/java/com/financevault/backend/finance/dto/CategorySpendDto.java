package com.financevault.backend.finance.dto;

import java.math.BigDecimal;

public record CategorySpendDto(String name, BigDecimal amount, int percent) {}
