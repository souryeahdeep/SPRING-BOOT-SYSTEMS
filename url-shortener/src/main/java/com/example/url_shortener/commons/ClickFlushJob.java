package com.example.url_shortener.commons;
import java.util.ArrayList;
import java.util.List;

import com.example.url_shortener.repo.ShortUrlRepository;
import com.example.url_shortener.service.UrlService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Moves click counts buffered in Redis into Postgres, so a redirect never
 * causes a database write. GETDEL is atomic, so running several app instances is safe.
 */
@Component
public class ClickFlushJob {

    private static final Logger log = LoggerFactory.getLogger(ClickFlushJob.class);

    private final StringRedisTemplate redis;
    private final ShortUrlRepository repo;

    public ClickFlushJob(StringRedisTemplate redis, ShortUrlRepository repo) {
        this.redis = redis;
        this.repo = repo;
    }

    @Scheduled(fixedDelayString = "${app.click-flush-ms:30000}")
    public void flush() {
        List<String> keys = new ArrayList<>();
        ScanOptions options = ScanOptions.scanOptions()
                .match(UrlService.CLICKS_PREFIX + "*")
                .count(200)
                .build();
        try (Cursor<String> cursor = redis.scan(options)) {
            cursor.forEachRemaining(keys::add);
        }

        for (String key : keys) {
            String value = redis.opsForValue().getAndDelete(key);
            if (value == null) continue;

            long clicks = Long.parseLong(value);
            String code = key.substring(UrlService.CLICKS_PREFIX.length());
            try {
                repo.addClicks(code, clicks);
            } catch (Exception e) {
                redis.opsForValue().increment(key, clicks);   // put it back, retry next run
                log.warn("Could not flush {} clicks for {}", clicks, code, e);
            }
        }
    }
}
