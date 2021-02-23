package com.szdk;

import java.util.concurrent.ConcurrentHashMap;

public class RateLimiter {

    private final long rateLimitMs;
    private final ConcurrentHashMap<String, Long> lastRequestAt = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Object> hostLocks = new ConcurrentHashMap<>();

    public RateLimiter(long rateLimitMs) {
        this.rateLimitMs = Math.max(0, rateLimitMs);
    }

    public void acquire(String host) {
        if (rateLimitMs <= 0 || host == null) {
            return;
        }
        //todo: verify
        Object lock = hostLocks.computeIfAbsent(host, h -> new Object());
        synchronized (lock) {
            long now = System.currentTimeMillis();
            Long last = lastRequestAt.get(host);
            if (last != null) {
                long elapsed = now - last;
                long waitMs = rateLimitMs - elapsed;
                if (waitMs > 0) {
                    try {
                        Thread.sleep(waitMs);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
            lastRequestAt.put(host, System.currentTimeMillis());
        }
    }
}
