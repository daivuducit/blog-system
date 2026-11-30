package org.daivu.blogsystem.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.daivu.blogsystem.exception.AppException;
import org.daivu.blogsystem.exception.ErrorCode;
import org.redisson.api.RAtomicLong;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class LoginRateLimiter {

    private static final String KEY_PREFIX = "blog:ratelimit:login:";

    private final RedissonClient redisson;

    @Value("${app.rate-limit.login.max-failures:5}")
    private int maxFailures;

    @Value("${app.rate-limit.login.window-seconds:900}")
    private long windowSeconds;

    public void assertNotLocked(String ip, String username) {
        long retryAfter = remainingLockSeconds(key(ip, username));
        if (retryAfter > 0) {
            throw new AppException(ErrorCode.TOO_MANY_LOGIN_ATTEMPTS,
                    Map.of("retryAfterSeconds", String.valueOf(retryAfter)));
        }
    }

    public void recordFailure(String ip, String username) {
        try {
            RAtomicLong counter = redisson.getAtomicLong(key(ip, username));
            counter.incrementAndGet();
            if (counter.remainTimeToLive() == -1) {
                counter.expire(Duration.ofSeconds(windowSeconds));
            }
        } catch (RuntimeException ex) {
            log.warn("Login rate limiter unavailable (recordFailure): {}", ex.toString());
        }
    }

    public void reset(String ip, String username) {
        try {
            redisson.getAtomicLong(key(ip, username)).delete();
        } catch (RuntimeException ex) {
            log.warn("Login rate limiter unavailable (reset): {}", ex.toString());
        }
    }

    private long remainingLockSeconds(String key) {
        try {
            RAtomicLong counter = redisson.getAtomicLong(key);
            if (counter.get() < maxFailures) {
                return 0;
            }
            long ttlMillis = counter.remainTimeToLive();
            if (ttlMillis < 0) {
                counter.expire(Duration.ofSeconds(windowSeconds));
                ttlMillis = windowSeconds * 1000;
            }
            return Math.max(1, (ttlMillis + 999) / 1000);
        } catch (RuntimeException ex) {
            log.warn("Login rate limiter unavailable (check): {}", ex.toString());
            return 0;
        }
    }

    private String key(String ip, String username) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((ip + "|" + username).getBytes(StandardCharsets.UTF_8));
            return KEY_PREFIX + HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
