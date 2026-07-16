package com.financevault.backend.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

/**
 * Opaque, revocable refresh tokens - unlike the short-lived JWT access token, these are looked
 * up server-side on every use, so a token can be invalidated (logout, rotation) before it expires.
 * Only a SHA-256 hash of the token is ever persisted.
 */
@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final long expirationDays;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository,
                                @Value("${app.security.refresh-token-expiration-days}") long expirationDays) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.expirationDays = expirationDays;
    }

    @Transactional
    public String issue(UUID userId) {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        RefreshToken entity = new RefreshToken(userId, hash(rawToken), Instant.now().plus(expirationDays, ChronoUnit.DAYS));
        refreshTokenRepository.save(entity);

        return rawToken;
    }

    /** Validates the token, revokes it, and issues a replacement (rotation) for the same user. */
    @Transactional
    public Optional<RotatedToken> rotate(String rawToken) {
        Optional<RefreshToken> existing = refreshTokenRepository.findByTokenHash(hash(rawToken));

        if (existing.isEmpty() || existing.get().isRevoked() || existing.get().getExpiresAt().isBefore(Instant.now())) {
            return Optional.empty();
        }

        RefreshToken token = existing.get();
        token.setRevoked(true);

        String newRawToken = issue(token.getUserId());
        return Optional.of(new RotatedToken(token.getUserId(), newRawToken));
    }

    @Transactional
    public void revoke(String rawToken) {
        refreshTokenRepository.findByTokenHash(hash(rawToken))
                .ifPresent(token -> token.setRevoked(true));
    }

    /** Signs the user out of every device/session - used after a password reset. */
    @Transactional
    public void revokeAllForUser(UUID userId) {
        refreshTokenRepository.revokeAllForUser(userId);
    }

    private String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to hash refresh token", ex);
        }
    }

    public record RotatedToken(UUID userId, String rawToken) {}
}
