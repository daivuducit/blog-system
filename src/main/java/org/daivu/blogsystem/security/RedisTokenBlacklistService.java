package org.daivu.blogsystem.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
public class RedisTokenBlacklistService implements TokenBlacklistService {

    private static final String KEY_PREFIX = "blog:auth:blacklist:";

    private final RedissonClient redisson;

    @Override
    public void blacklist(String tokenId, Instant expiresAt) {
        Duration ttl = Duration.between(Instant.now(), expiresAt);
        if (ttl.isNegative() || ttl.isZero()) {
            return;
        }
        RBucket<String> bucket = redisson.getBucket(KEY_PREFIX + tokenId, StringCodec.INSTANCE);
        bucket.set("1", ttl);
    }

    @Override
    public boolean isBlacklisted(String tokenId) {
        try {
            return redisson.getBucket(KEY_PREFIX + tokenId, StringCodec.INSTANCE).isExists();
        } catch (RuntimeException ex) {
            log.error("Redis unavailable while checking token blacklist, rejecting token: {}", ex.toString());
            return true;
        }
    }
}
