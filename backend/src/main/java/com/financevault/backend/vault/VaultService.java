package com.financevault.backend.vault;

import com.financevault.backend.auth.UserRepository;
import com.financevault.backend.common.ResourceNotFoundException;
import com.financevault.backend.vault.dto.VaultEntryRequest;
import com.financevault.backend.vault.dto.VaultEntryResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.util.List;
import java.util.UUID;

@Service
public class VaultService {

    private final VaultRepository vaultRepository;
    private final EncryptionService encryptionService;
    private final UserRepository userRepository;

    public VaultService(VaultRepository vaultRepository, EncryptionService encryptionService,
                         UserRepository userRepository) {
        this.vaultRepository = vaultRepository;
        this.encryptionService = encryptionService;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<VaultEntryResponse> listEntries(UUID userId) {
        SecretKey dek = resolveDek(userId);
        return vaultRepository.findByUserIdOrderBySiteNameAsc(userId).stream()
                .map(entry -> toResponse(entry, dek))
                .toList();
    }

    @Transactional
    public VaultEntryResponse createEntry(UUID userId, VaultEntryRequest request) {
        SecretKey dek = resolveDek(userId);

        VaultEntry entry = new VaultEntry(
                userId,
                request.siteName(),
                request.siteUrl(),
                encryptionService.encrypt(request.username(), dek),
                encryptionService.encrypt(request.password(), dek),
                request.notes() == null ? null : encryptionService.encrypt(request.notes(), dek)
        );

        entry = vaultRepository.save(entry);
        return toResponse(entry, dek);
    }

    @Transactional
    public VaultEntryResponse updateEntry(UUID userId, UUID entryId, VaultEntryRequest request) {
        VaultEntry entry = vaultRepository.findByIdAndUserId(entryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Vault entry not found"));
        SecretKey dek = resolveDek(userId);

        entry.setSiteName(request.siteName());
        entry.setSiteUrl(request.siteUrl());
        entry.setUsernameEncrypted(encryptionService.encrypt(request.username(), dek));
        entry.setPasswordEncrypted(encryptionService.encrypt(request.password(), dek));
        entry.setNotesEncrypted(request.notes() == null ? null : encryptionService.encrypt(request.notes(), dek));

        return toResponse(entry, dek);
    }

    @Transactional
    public void deleteEntry(UUID userId, UUID entryId) {
        vaultRepository.findByIdAndUserId(entryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Vault entry not found"));
        vaultRepository.deleteByIdAndUserId(entryId, userId);
    }

    private SecretKey resolveDek(UUID userId) {
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return encryptionService.unwrapDek(user.getDekEncrypted());
    }

    private VaultEntryResponse toResponse(VaultEntry entry, SecretKey dek) {
        return new VaultEntryResponse(
                entry.getId(),
                entry.getSiteName(),
                entry.getSiteUrl(),
                encryptionService.decrypt(entry.getUsernameEncrypted(), dek),
                encryptionService.decrypt(entry.getPasswordEncrypted(), dek),
                entry.getNotesEncrypted() == null ? null : encryptionService.decrypt(entry.getNotesEncrypted(), dek),
                entry.getUpdatedAt()
        );
    }
}
