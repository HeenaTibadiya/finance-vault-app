package com.financevault.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record TwoFactorChallengeRequest(
        @NotBlank String preAuthToken,
        @NotBlank String code
) {}
