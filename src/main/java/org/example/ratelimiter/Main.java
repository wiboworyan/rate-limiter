package org.example.ratelimiter;

import org.example.ratelimiter.slidingwindow.SlidingWindowLogRateLimiter;
import org.example.ratelimiter.tokenbucket.TokenBucketRateLimiter;

public class Main {

    public static void main(String[] args) {
        slidingWindowDemo();
        tokenBucketDemo();
    }

    private static void slidingWindowDemo() {
        printSectionHeader("Sliding Window Demo");
        RateLimiter limiter =
                new SlidingWindowLogRateLimiter(
                        5,
                        10_000
                );

        String userId = "user-1";
        executeRequests(limiter, userId);
        try {
            Thread.sleep(10_000);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        boolean allowed = limiter.allowRequest(userId);
        System.out.println(buildWindowResetMessage(allowed));
    }

    private static void tokenBucketDemo() {
        printSectionHeader("Token Bucket Demo");
        RateLimiter limiter =
                new TokenBucketRateLimiter(
                        5,
                        10_000
                );
        String userId = "user-2";
        executeRequests(limiter, userId);
    }

    private static void executeRequests(RateLimiter limiter, String userId) {
        for (int i = 1; i <= 7; i++) {
            boolean allowed = limiter.allowRequest(userId);
            long retryAfterMs = allowed ? 0 : limiter.getRetryAfterMs(userId);
            System.out.println(
                    buildRequestMessage(
                            i,
                            allowed,
                            retryAfterMs
                    )
            );
        }
    }

    private static String buildRequestMessage(int requestNumber, boolean allowed, long retryAfterMs) {
        return String.format(
                "requestNumber=%d allowed=%s retryAfterMs=%d",
                requestNumber,
                allowed,
                retryAfterMs
        );
    }

    private static String buildWindowResetMessage(boolean allowed) {
        return String.format("afterWindowReset allowed=%s%n", allowed);
    }

    private static void printSectionHeader(String title) {
        System.out.printf("=== %s ===%n", title);
    }
}