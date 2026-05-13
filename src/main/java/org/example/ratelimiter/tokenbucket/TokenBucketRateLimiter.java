package org.example.ratelimiter.tokenbucket;

import org.example.ratelimiter.RateLimiter;

import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TokenBucketRateLimiter implements RateLimiter {

    private static final class Bucket {
        private double availableTokens;
        private long lastRefillTimestamp;

        private Bucket(double availableTokens, long lastRefillTimestamp) {
            this.availableTokens = availableTokens;
            this.lastRefillTimestamp = lastRefillTimestamp;
        }

        private boolean isFull(int capacity) {
            return availableTokens >= capacity;
        }
    }

    private final int capacity;
    private final double refillRatePerMs;
    private final Clock clock;
    private final Map<String, Bucket> buckets;

    public TokenBucketRateLimiter(int capacity, long refillDurationMs) {
        this(capacity, refillDurationMs, Clock.systemUTC());
    }

    public TokenBucketRateLimiter(int capacity, long refillDurationMs, Clock clock) {
        validateArguments(capacity, refillDurationMs, clock);
        this.capacity = capacity;
        this.refillRatePerMs = (double) capacity / refillDurationMs;
        this.clock = clock;
        this.buckets = new ConcurrentHashMap<>();
    }

    @Override
    public boolean allowRequest(String userId) {
        validateUserId(userId);

        Bucket bucket = buckets.computeIfAbsent(
                userId,
                ignored -> new Bucket(capacity, currentTimeMillis())
        );

        synchronized (bucket) {
            refill(bucket);
            if (bucket.availableTokens < 1) {
                return false;
            }
            bucket.availableTokens -= 1;
            return true;
        }
    }

    @Override
    public long getRetryAfterMs(String userId) {
        validateUserId(userId);

        Bucket bucket = buckets.get(userId);
        if (bucket == null) {
            return 0;
        }

        synchronized (bucket) {
            refill(bucket);
            if (bucket.availableTokens >= 1) {
                if (bucket.isFull(capacity)) {
                    buckets.remove(userId, bucket);
                }
                return 0;
            }
            double missingTokens = 1 - bucket.availableTokens;
            return Math.max(0, (long) Math.ceil(missingTokens / refillRatePerMs));
        }
    }

    private void refill(Bucket bucket) {
        long now = currentTimeMillis();
        long elapsedMs = now - bucket.lastRefillTimestamp;
        if (elapsedMs <= 0) {
            return;
        }
        double refillAmount = elapsedMs * refillRatePerMs;
        bucket.availableTokens = Math.min(capacity, bucket.availableTokens + refillAmount);
        bucket.lastRefillTimestamp = now;
    }

    private long currentTimeMillis() {
        return clock.millis();
    }

    private void validateArguments(int capacity, long refillDurationMs, Clock clock) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be greater than 0");
        }

        if (refillDurationMs <= 0) {
            throw new IllegalArgumentException("refillDurationMs must be greater than 0");
        }

        if (clock == null) {
            throw new IllegalArgumentException("clock must not be null");
        }
    }

    private void validateUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("userId must not be null or blank");
        }
    }
}
