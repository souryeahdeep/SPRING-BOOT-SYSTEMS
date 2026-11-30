package com.example.url_shortener.models;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.SequenceGenerator;
import lombok.Setter;

@Entity
@Table(name = "short_url")
public class ShortUrl {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "short_url_seq_gen")
    @SequenceGenerator(name = "short_url_seq_gen", sequenceName = "short_url_id_seq", allocationSize = 1)
    private Long id;

    @Setter
    @Column(unique = true)
    private String code;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String originalUrl;

    @Column(nullable = false, length = 64)
    private String urlHash;

    @Column(nullable = false)
    private Instant createdAt;

    @Setter
    private Instant expiresAt;

    @Column(nullable = false)
    private long clickCount;

    protected ShortUrl() {}

    public ShortUrl(String originalUrl, String urlHash, Instant expiresAt) {
        this.originalUrl = originalUrl;
        this.urlHash = urlHash;
        this.createdAt = Instant.now();
        this.expiresAt = expiresAt;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getOriginalUrl() { return originalUrl; }
    public String getUrlHash() { return urlHash; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public long getClickCount() { return clickCount; }

    public boolean isExpired() {
        return expiresAt != null && expiresAt.isBefore(Instant.now());
    }
}