package com.financevault.backend.vault;

import com.financevault.backend.auth.User;
import com.financevault.backend.vault.dto.VaultEntryRequest;
import com.financevault.backend.vault.dto.VaultEntryResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/vault")
public class VaultController {

    private final VaultService vaultService;

    public VaultController(VaultService vaultService) {
        this.vaultService = vaultService;
    }

    @GetMapping
    public List<VaultEntryResponse> list(@AuthenticationPrincipal User user) {
        return vaultService.listEntries(user.getId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VaultEntryResponse create(@AuthenticationPrincipal User user, @Valid @RequestBody VaultEntryRequest request) {
        return vaultService.createEntry(user.getId(), request);
    }

    @PutMapping("/{id}")
    public VaultEntryResponse update(@AuthenticationPrincipal User user, @PathVariable UUID id,
                                      @Valid @RequestBody VaultEntryRequest request) {
        return vaultService.updateEntry(user.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        vaultService.deleteEntry(user.getId(), id);
    }
}
