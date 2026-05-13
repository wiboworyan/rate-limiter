package org.example.ratelimiter.slidingwindow;

import org.example.ratelimiter.RateLimiter;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class SlidingWindowLogRateLimiter implements RateLimiter {

    private static final class UserWindow {
        private final Deque<Long> requestTimestamps = new ArrayDeque<>();
    }

    private final int maxRequests;
    private final long windowSizeMs;
    private final Clock clock;
    private final Map<String, UserWindow> userWindows;

    public SlidingWindowLogRateLimiter(int maxRequests, long windowSizeMs) {
        this(maxRequests, windowSizeMs, Clock.systemUTC());
    }

    public SlidingWindowLogRateLimiter(int maxRequests, long windowSizeMs, Clock clock) {
        validateArguments(maxRequests, windowSizeMs, clock);
        this.maxRequests = maxRequests;
        this.windowSizeMs = windowSizeMs;
        this.clock = clock;
        this.userWindows = new ConcurrentHashMap<>();
    }

    @Override
    public boolean allowRequest(String userId) {
        validateUserId(userId);
        long now = currentTimeMillis();
        UserWindow userWindow = userWindows.computeIfAbsent(
                userId,
                ignored -> new UserWindow()
        );

        synchronized (userWindow) {
            evictExpiredRequests(userWindow.requestTimestamps, now);
            if (hasReachedLimit(userWindow.requestTimestamps)) {
                return false;
            }
            userWindow.requestTimestamps.addLast(now);
            return true;
        }
    }

    @Override
    public long getRetryAfterMs(String userId) {
        validateUserId(userId);
        UserWindow userWindow = userWindows.get(userId);
        if (userWindow == null) {
            return 0;
        }

        long now = currentTimeMillis();
        synchronized (userWindow) {
            evictExpiredRequests(userWindow.requestTimestamps, now);

            if (userWindow.requestTimestamps.isEmpty()) {
                userWindows.remove(userId, userWindow);
                return 0;
            }

            if (!hasReachedLimit(userWindow.requestTimestamps)) {
                return 0;
            }

            long oldestRequest = userWindow.requestTimestamps.peekFirst();
            long elapsedMs = now - oldestRequest;

            return Math.max(0, windowSizeMs - elapsedMs);
        }
    }

    private boolean hasReachedLimit(Deque<Long> requests) {
        return requests.size() >= maxRequests;
    }

    private void evictExpiredRequests(Deque<Long> requests, long now) {
        long expirationBoundary = now - windowSizeMs;
        while (!requests.isEmpty() && requests.peekFirst() <= expirationBoundary) {
            requests.pollFirst();
        }
    }

    private long currentTimeMillis() {
        return clock.millis();
    }

    private void validateArguments(int maxRequests, long windowSizeMs, Clock clock) {
        if (maxRequests <= 0) {
            throw new IllegalArgumentException("maxRequests must be greater than 0");
        }
        if (windowSizeMs <= 0) {
            throw new IllegalArgumentException("windowSizeMs must be greater than 0");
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
