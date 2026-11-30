package com.example.url_shortener.service;


import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;

import com.example.url_shortener.models.ShortUrl;
import com.example.url_shortener.repo.ShortUrlRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class UrlService {

    private static final String CODE_PREFIX = "url:code:";   // code -> original url (cache)
    private static final String MISS_PREFIX = "url:miss:";   // code -> "1" (negative cache)
    public static final String CLICKS_PREFIX = "url:clicks:";       // code -> pending click count
    private final TransactionTemplate tx;

    // 62^5: guarantees codes are at least 6 characters long
    private static final long ID_OFFSET = 916_132_832L;
    private static final Duration MISS_TTL = Duration.ofSeconds(60);

    private final ShortUrlRepository repo;
    private final StringRedisTemplate redis;
    private final Duration linkTtl;    // null = links never expire
    private final Duration cacheTtl;

    public UrlService(ShortUrlRepository repo,
                      TransactionTemplate tx,
                      StringRedisTemplate redis,
                      @Value("${app.ttl-days:0}") long ttlDays,
                      @Value("${app.cache-ttl-hours:24}") long cacheTtlHours) {
        this.repo = repo;
        this.tx = tx;

        this.redis = redis;
        this.linkTtl = ttlDays > 0 ? Duration.ofDays(ttlDays) : null;
        this.cacheTtl = Duration.ofHours(cacheTtlHours);
    }

    /** Returns the short code for the given URL, reusing an existing one if present. */
    public String shorten(String originalUrl) {
        validate(originalUrl);

        String hash = sha256(originalUrl);
        Instant newExpiry = linkTtl == null ? null : Instant.now().plus(linkTtl);

        ShortUrl entity = repo.findByUrlHash(hash).orElse(null);
        if (entity == null) {
            try {
                entity = createNew(originalUrl, hash, newExpiry);
            } catch (DataIntegrityViolationException e) {
                // Another request inserted the same URL at the same moment: use theirs.
                entity = repo.findByUrlHash(hash).orElseThrow(() -> e);
            }
        }

        if (entity.isExpired()) {           // same URL submitted again after expiry: revive it
            entity.setExpiresAt(newExpiry);
            entity = repo.save(entity);
        }

        cache(entity);
        redis.delete(MISS_PREFIX + entity.getCode());
        return entity.getCode();
    }

    /** Cache-aside lookup: Redis first, then Postgres. */
    public Optional<String> resolve(String code) {
        String cached = redis.opsForValue().get(CODE_PREFIX + code);
        if (cached != null) {
            recordClick(code);
            return Optional.of(cached);
        }
        if (Boolean.TRUE.equals(redis.hasKey(MISS_PREFIX + code))) {
            return Optional.empty();        // known-bad code, skip the database
        }

        Optional<ShortUrl> found = repo.findByCode(code).filter(u -> !u.isExpired());
        if (found.isEmpty()) {
            redis.opsForValue().set(MISS_PREFIX + code, "1", MISS_TTL);
            return Optional.empty();
        }

        cache(found.get());
        recordClick(code);
        return Optional.of(found.get().getOriginalUrl());
    }

    private ShortUrl createNew(String originalUrl, String hash, Instant expiry) {
        return tx.execute(status -> {
            ShortUrl e = repo.save(new ShortUrl(originalUrl, hash, expiry));
            e.setCode(Base62.encode(e.getId() + ID_OFFSET));
            return e;
        });
    }

    private void cache(ShortUrl entity) {
        Duration ttl = cacheTtl;
        if (entity.getExpiresAt() != null) {
            Duration remaining = Duration.between(Instant.now(), entity.getExpiresAt());
            if (remaining.isZero() || remaining.isNegative()) return;
            if (remaining.compareTo(ttl) < 0) ttl = remaining;   // never outlive the link itself
        }
        redis.opsForValue().set(CODE_PREFIX + entity.getCode(), entity.getOriginalUrl(), ttl);
    }

    /** Cheap in-memory increment; ClickFlushJob writes the totals to Postgres in batches. */
    private void recordClick(String code) {
        redis.opsForValue().increment(CLICKS_PREFIX + code);
    }

    private static void validate(String url) {
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            boolean ok = uri.getHost() != null
                    && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme));
            if (!ok) throw new IllegalArgumentException();
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("URL must be a valid http or https URL");
        }
    }

    private static String sha256(String s) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public Optional<String> getClickCount(String code) {
        String clicks = redis.opsForValue().get(CLICKS_PREFIX + code);
        return Optional.ofNullable(clicks);
    }
}