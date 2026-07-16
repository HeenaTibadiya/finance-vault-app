package com.financevault.backend.auth.dto;

public record TwoFactorSetupResponse(String secret, String otpAuthUri) {}
