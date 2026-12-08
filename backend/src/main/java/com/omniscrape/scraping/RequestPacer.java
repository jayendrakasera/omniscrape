package com.omniscrape.scraping;

import java.net.URI;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Component;

@Component
public class RequestPacer {
    private static final long MIN_INTERVAL_MILLIS = 750;
    private final ConcurrentMap<String, Object> locks = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Long> lastRequest = new ConcurrentHashMap<>();

    public void await(URI uri) throws InterruptedException {
        String key = uri.getScheme().toLowerCase() + "://" + uri.getAuthority().toLowerCase();
        Object lock = locks.computeIfAbsent(key, ignored -> new Object());
        synchronized (lock) {
            long previous = lastRequest.getOrDefault(key, 0L);
            long remaining = MIN_INTERVAL_MILLIS - (System.currentTimeMillis() - previous);
            if (remaining > 0) Thread.sleep(remaining);
            lastRequest.put(key, System.currentTimeMillis());
        }
    }
}
