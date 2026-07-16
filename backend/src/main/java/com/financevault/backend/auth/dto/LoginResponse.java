package com.financevault.backend.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record LoginResponse(
        boolean requiresTwoFactor,
        String preAuthToken,
        String token,
        Long expiresIn,
        String refreshToken,
        UserProfileDto user
) {

    public static LoginResponse twoFactorRequired(String preAuthToken) {
        return new LoginResponse(true, preAuthToken, null, null, null, null);
    }

    public static LoginResponse authenticated(AuthResponse response) {
        return new LoginResponse(false, null, response.token(), response.expiresIn(), response.refreshToken(), response.user());
    }
}
