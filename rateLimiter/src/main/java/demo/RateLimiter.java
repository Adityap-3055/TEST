package main.java.demo;

public interface RateLimiter {
  RateLimitResult check(String clientKey);
}

