package com.myapp.myapp.security;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

import com.myapp.myapp.config.RateLimitProperties;
import com.myapp.myapp.exception.TooManyRequestsException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthRateLimiter {

    private final RateLimitProperties properties;
    private final ConcurrentHashMap<String, Deque<Long>> attempts = new ConcurrentHashMap<>();

    public void checkAllowed(String key) {
        if (!properties.isEnabled()) {
            return;
        }
        long nowMillis = Instant.now().toEpochMilli();
        long windowMillis = Math.max(properties.getLoginWindowSeconds(), 1L) * 1000L;
        int maxAttempts = Math.max(properties.getLoginMaxAttempts(), 1);

        Deque<Long> timestamps = attempts.get(key);
        if (timestamps == null) {
            return;
        }

        synchronized (timestamps) {
            pruneExpired(timestamps, nowMillis - windowMillis);
            if (timestamps.size() >= maxAttempts) {
                long oldest = timestamps.peekFirst();
                long remainingMillis = Math.max((oldest + windowMillis) - nowMillis, 1000L);
                long retryAfterSeconds = (remainingMillis + 999L) / 1000L;
                throw new TooManyRequestsException(
                        "Quá nhiều lần đăng nhập thất bại. Vui lòng thử lại sau " + retryAfterSeconds + " giây",
                        retryAfterSeconds);
            }
        }
    }

    public void recordFailure(String key) {
        if (!properties.isEnabled()) {
            return;
        }
        long nowMillis = Instant.now().toEpochMilli();
        long windowMillis = Math.max(properties.getLoginWindowSeconds(), 1L) * 1000L;

        Deque<Long> timestamps = attempts.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (timestamps) {
            pruneExpired(timestamps, nowMillis - windowMillis);
            timestamps.addLast(nowMillis);
        }
    }

    public void recordSuccess(String key) {
        attempts.remove(key);
    }

    public void clearAll() {
        attempts.clear();
    }

    private void pruneExpired(Deque<Long> timestamps, long cutoffMillis) {
        while (!timestamps.isEmpty() && timestamps.peekFirst() < cutoffMillis) {
            timestamps.pollFirst();
        }
    }
}

