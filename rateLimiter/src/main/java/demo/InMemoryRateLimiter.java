package main.java.demo;

import java.util.concurrent.ConcurrentHashMap;

public class InMemoryRateLimiter implements RateLimiter {
  private final ConcurrentHashMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();
  private final int capacity;
  private final double refillPerMillis;

  public InMemoryRateLimiter(int capacity, long refillPeriodMillis) {
    this.capacity = capacity;
    this.refillPerMillis = (double) capacity / refillPeriodMillis;
  }

  @Override
  public RateLimitResult check(String clientKey) {
    long now = System.currentTimeMillis();
    TokenBucket bucket = buckets.computeIfAbsent(clientKey, key -> new TokenBucket(capacity, now));

    synchronized (bucket) {
      double replenished = bucket.tokens + (now - bucket.lastRefillMillis) * refillPerMillis;
      bucket.tokens = Math.min(capacity, replenished);
      bucket.lastRefillMillis = now;

      boolean allowed = bucket.tokens >= 1.0;
      if (allowed) {
        bucket.tokens -= 1.0;
      }

      int remaining = Math.max(0, (int) Math.floor(bucket.tokens));
      long retryAfterMillis = allowed ? 0L : (long) Math.ceil((1.0 - bucket.tokens) / refillPerMillis);
      long retryAfterSeconds = (long) Math.ceil(retryAfterMillis / 1000.0);
      return new RateLimitResult(allowed, capacity, remaining, retryAfterSeconds);
    }
  }

  private static final class TokenBucket {
    private double tokens;
    private long lastRefillMillis;

    private TokenBucket(double tokens, long lastRefillMillis) {
      this.tokens = tokens;
      this.lastRefillMillis = lastRefillMillis;
    }
  }
}

