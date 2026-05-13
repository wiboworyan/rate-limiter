package com.example.ratelimiter;

import org.example.ratelimiter.RateLimiter;
import org.example.ratelimiter.slidingwindow.SlidingWindowLogRateLimiter;

public class RateLimiterDemoTest {

    public static void main(String[] args) throws InterruptedException {
        shouldAllowRequestsWithinLimit();
        shouldRejectRequestsExceedingLimit();
        shouldAllowAgainAfterWindowExpires();
        System.out.println("All demo tests passed.");
    }

    private static void shouldAllowRequestsWithinLimit() {
        RateLimiter limiter = new SlidingWindowLogRateLimiter(3, 5000);
        assert limiter.allowRequest("u1");
        assert limiter.allowRequest("u1");
        assert limiter.allowRequest("u1");
    }

    private static void shouldRejectRequestsExceedingLimit() {
        RateLimiter limiter = new SlidingWindowLogRateLimiter(2, 5000);
        assert limiter.allowRequest("u1");
        assert limiter.allowRequest("u1");
        assert !limiter.allowRequest("u1");
    }

    private static void shouldAllowAgainAfterWindowExpires() throws InterruptedException {
        RateLimiter limiter = new SlidingWindowLogRateLimiter(1, 1000);
        assert limiter.allowRequest("u1");
        assert !limiter.allowRequest("u1");
        Thread.sleep(1100);
        assert limiter.allowRequest("u1");
    }
}
