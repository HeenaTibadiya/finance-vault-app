package com.financevault.backend.auth.dto;

public record AuthResponse(String token, long expiresIn, String refreshToken, UserProfileDto user) {}
