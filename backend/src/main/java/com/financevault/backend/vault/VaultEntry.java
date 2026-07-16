package com.financevault.backend.vault;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "vault_entries")
public class VaultEntry {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "site_name", nullable = false)
    private String siteName;

    @Column(name = "site_url")
    private String siteUrl;

    @Column(name = "username_encrypted", nullable = false, columnDefinition = "text")
    private String usernameEncrypted;

    @Column(name = "password_encrypted", nullable = false, columnDefinition = "text")
    private String passwordEncrypted;

    @Column(name = "notes_encrypted", columnDefinition = "text")
    private String notesEncrypted;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected VaultEntry() {
    }

    public VaultEntry(UUID userId, String siteName, String siteUrl,
                       String usernameEncrypted, String passwordEncrypted, String notesEncrypted) {
        this.userId = userId;
        this.siteName = siteName;
        this.siteUrl = siteUrl;
        this.usernameEncrypted = usernameEncrypted;
        this.passwordEncrypted = passwordEncrypted;
        this.notesEncrypted = notesEncrypted;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getSiteName() {
        return siteName;
    }

    public void setSiteName(String siteName) {
        this.siteName = siteName;
    }

    public String getSiteUrl() {
        return siteUrl;
    }

    public void setSiteUrl(String siteUrl) {
        this.siteUrl = siteUrl;
    }

    public String getUsernameEncrypted() {
        return usernameEncrypted;
    }

    public void setUsernameEncrypted(String usernameEncrypted) {
        this.usernameEncrypted = usernameEncrypted;
    }

    public String getPasswordEncrypted() {
        return passwordEncrypted;
    }

    public void setPasswordEncrypted(String passwordEncrypted) {
        this.passwordEncrypted = passwordEncrypted;
    }

    public String getNotesEncrypted() {
        return notesEncrypted;
    }

    public void setNotesEncrypted(String notesEncrypted) {
        this.notesEncrypted = notesEncrypted;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
