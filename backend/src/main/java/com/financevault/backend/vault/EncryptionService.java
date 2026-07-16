package com.financevault.backend.vault;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Envelope encryption for vault secrets. Each user gets a random 256-bit data-encryption-key
 * (DEK) generated at registration; the DEK itself is encrypted ("wrapped") with a server-side
 * key-encryption-key (KEK) and stored alongside the user. The KEK is never persisted - it is
 * re-derived on every boot from a master passphrase + static salt via PBKDF2WithHmacSHA256.
 */
@Service
public class EncryptionService {

    private static final int GCM_IV_LENGTH_BYTES = 12;
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int PBKDF2_ITERATIONS = 100_000;
    private static final int KEY_LENGTH_BITS = 256;

    private final SecretKey keyEncryptionKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public EncryptionService(@Value("${app.security.master-passphrase}") String masterPassphrase,
                              @Value("${app.security.kek-salt}") String kekSaltBase64) {
        byte[] salt = Base64.getDecoder().decode(kekSaltBase64);
        this.keyEncryptionKey = deriveKey(masterPassphrase.toCharArray(), salt);
    }

    public String generateWrappedDek() {
        byte[] dekBytes = new byte[32];
        secureRandom.nextBytes(dekBytes);
        return encrypt(Base64.getEncoder().encodeToString(dekBytes), keyEncryptionKey);
    }

    public SecretKey unwrapDek(String wrappedDek) {
        String dekBase64 = decrypt(wrappedDek, keyEncryptionKey);
        return new SecretKeySpec(Base64.getDecoder().decode(dekBase64), "AES");
    }

    public String encrypt(String plaintext, SecretKey key) {
        try {
            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            byte[] combined = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);

            return Base64.getEncoder().encodeToString(combined);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to encrypt value", ex);
        }
    }

    public String decrypt(String payloadBase64, SecretKey key) {
        try {
            byte[] combined = Base64.getDecoder().decode(payloadBase64);
            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            byte[] ciphertext = new byte[combined.length - GCM_IV_LENGTH_BYTES];
            System.arraycopy(combined, 0, iv, 0, iv.length);
            System.arraycopy(combined, iv.length, ciphertext, 0, ciphertext.length);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] plaintext = cipher.doFinal(ciphertext);

            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to decrypt value", ex);
        }
    }

    private SecretKey deriveKey(char[] passphrase, byte[] salt) {
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            PBEKeySpec spec = new PBEKeySpec(passphrase, salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS);
            byte[] keyBytes = factory.generateSecret(spec).getEncoded();
            return new SecretKeySpec(keyBytes, "AES");
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to derive key-encryption-key", ex);
        }
    }
}
