package com.financevault.backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private static final String PURPOSE_ACCESS = "access";
    private static final String PURPOSE_TWO_FACTOR_PENDING = "2fa_pending";
    private static final long TWO_FACTOR_PENDING_MINUTES = 5;

    private final SecretKey key;
    private final long expirationMinutes;

    public JwtService(@Value("${app.security.jwt-secret}") String secret,
                       @Value("${app.security.jwt-expiration-minutes}") long expirationMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = expirationMinutes;
    }

    public String generateAccessToken(UUID userId, String email) {
        return buildToken(userId, email, PURPOSE_ACCESS, expirationMinutes);
    }

    public String generateTwoFactorPendingToken(UUID userId, String email) {
        return buildToken(userId, email, PURPOSE_TWO_FACTOR_PENDING, TWO_FACTOR_PENDING_MINUTES);
    }

    public long getExpirationSeconds() {
        return expirationMinutes * 60;
    }

    public UUID extractUserId(String token) {
        return UUID.fromString(parseClaims(token).getSubject());
    }

    public boolean isValidAccessToken(String token) {
        return isValidWithPurpose(token, PURPOSE_ACCESS);
    }

    public boolean isValidTwoFactorPendingToken(String token) {
        return isValidWithPurpose(token, PURPOSE_TWO_FACTOR_PENDING);
    }

    private boolean isValidWithPurpose(String token, String expectedPurpose) {
        try {
            Claims claims = parseClaims(token);
            return expectedPurpose.equals(claims.get("purpose", String.class));
        } catch (Exception ex) {
            return false;
        }
    }

    private String buildToken(UUID userId, String email, String purpose, long minutesValid) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("email", email)
                .claim("purpose", purpose)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(minutesValid, ChronoUnit.MINUTES)))
                .signWith(key)
                .compact();
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
