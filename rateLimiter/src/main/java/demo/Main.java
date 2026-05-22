package main.java.demo;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import main.java.demo.InMemoryRateLimiter;
import main.java.demo.RateLimiter;

public class Main {

  private static final int LIMIT = 5;
  private static final long REFILL_PERIOD_MILLIS = 10_000L;

  public static void main(String[] args) throws IOException {
    int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));

    InMemoryRateLimiter inMemoryLimiter = new InMemoryRateLimiter(LIMIT, REFILL_PERIOD_MILLIS);

    HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
    server.createContext("/health", exchange -> sendJson(exchange, 200, "{\"status\":\"ok\"}", 0));
    server.createContext("/limited/memory", new RateLimitedHandler(inMemoryLimiter));
    server.setExecutor(Executors.newFixedThreadPool(8));

    Runtime.getRuntime().addShutdownHook(new Thread(() -> {
      server.stop(0);
    }));

    server.start();
    System.out.println("Rate limiter demo running on http://localhost:" + port);
    System.out.println("Algorithm: token bucket (5 requests, fully refilled every 10 seconds)");
    System.out.println("In-memory endpoint: GET /limited/memory?clientId=alice");
  }

  static class RateLimitedHandler implements HttpHandler {
    private final RateLimiter limiter;

    RateLimitedHandler(RateLimiter limiter) {
      this.limiter = limiter;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
      if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
        sendJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}", 0);
        return;
      }

      String clientKey = getClientKey(exchange);

      try {
        RateLimitResult result = limiter.check(clientKey);
        if (result.isAllowed()) {
          String body = String.format(
              "{\"backend\":\"%s\",\"message\":\"request accepted\",\"clientId\":\"%s\",\"limit\":%d,\"remaining\":%d}",
              "memory", escapeJson(clientKey), result.getLimit(), result.getRemaining());
          sendJson(exchange, 200, body, 0);
          return;
        }

        String body = String.format(
            "{\"backend\":\"%s\",\"error\":\"Too Many Requests\",\"clientId\":\"%s\",\"limit\":%d,\"retryAfterSeconds\":%d}",
            "memory", escapeJson(clientKey), result.getLimit(), result.getRetryAfterSeconds());
        sendJson(exchange, 429, body, result.getRetryAfterSeconds());
      } catch (Exception limiterIssue) {
        String body = String.format(
            "{\"backend\":\"memory\",\"error\":\"Rate limiter unavailable\",\"details\":\"%s\"}",
            escapeJson(limiterIssue.getClass().getSimpleName()));
        sendJson(exchange, 503, body, 0);
      }
    }
  }

  private static String getClientKey(HttpExchange exchange) {
    String query = exchange.getRequestURI().getRawQuery();
    Map<String, String> queryMap = parseQuery(query);
    String clientId = queryMap.get("clientId");
    if (clientId != null && !clientId.trim().isEmpty()) {
      return clientId.trim();
    }
    return exchange.getRemoteAddress().getAddress().getHostAddress();
  }

  private static Map<String, String> parseQuery(String query) {
    Map<String, String> values = new HashMap<>();
    if (query == null || query.isEmpty()) {
      return values;
    }

    String[] pairs = query.split("&");
    for (String pair : pairs) {
      String[] parts = pair.split("=", 2);
      String key = urlDecode(parts[0]);
      String value = parts.length > 1 ? urlDecode(parts[1]) : "";
      values.put(key, value);
    }
    return values;
  }

  private static String urlDecode(String value) {
    return URLDecoder.decode(value, StandardCharsets.UTF_8);
  }

  private static String escapeJson(String value) {
    return value.replace("\\", "\\\\").replace("\"", "\\\"");
  }

  private static void sendJson(HttpExchange exchange, int status, String body, long retryAfterSeconds) throws IOException {
    byte[] response = body.getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
    if (retryAfterSeconds > 0) {
      exchange.getResponseHeaders().set("Retry-After", String.valueOf(retryAfterSeconds));
    }
    exchange.sendResponseHeaders(status, response.length);
    try (OutputStream os = exchange.getResponseBody()) {
      os.write(response);
    }
  }
}

