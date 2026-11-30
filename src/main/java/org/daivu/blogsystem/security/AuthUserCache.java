package org.daivu.blogsystem.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.daivu.blogsystem.repository.UserRepository;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthUserCache {

    private static final String KEY_PREFIX = "blog:auth:user:";

    private final RedissonClient redisson;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    @Value("${app.cache.auth-user-ttl-seconds:600}")
    private long ttlSeconds;

    public Optional<CachedAuthUser> find(String username) {
        String key = KEY_PREFIX + username;

        try {
            RBucket<String> bucket = redisson.getBucket(key, StringCodec.INSTANCE);
            String json = bucket.get();
            if (json != null) {
                return Optional.of(objectMapper.readValue(json, CachedAuthUser.class));
            }
        } catch (RuntimeException ex) {
            log.warn("Auth user cache read failed for '{}', falling back to database: {}", username, ex.toString());
        }

        Optional<CachedAuthUser> fromDb = userRepository.findByUsernameAndDeletedAtIsNull(username)
                .map(CachedAuthUser::from);
        fromDb.ifPresent(user -> write(key, user));
        return fromDb;
    }

    public void evictAfterCommit(String username) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    evict(username);
                }
            });
        } else {
            evict(username);
        }
    }

    public void evict(String username) {
        try {
            redisson.getBucket(KEY_PREFIX + username, StringCodec.INSTANCE).delete();
        } catch (RuntimeException ex) {
            log.error("Could not evict auth cache for '{}', stale data may live up to {}s: {}",
                    username, ttlSeconds, ex.toString());
        }
    }

    private void write(String key, CachedAuthUser user) {
        try {
            RBucket<String> bucket = redisson.getBucket(key, StringCodec.INSTANCE);
            bucket.set(objectMapper.writeValueAsString(user), Duration.ofSeconds(ttlSeconds));
        } catch (RuntimeException ex) {
            log.warn("Auth user cache write failed for '{}': {}", user.username(), ex.toString());
        }
    }
}
