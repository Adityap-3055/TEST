package main.java.demo;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class DemoHarness {
  public static void main(String[] args) throws IOException, InterruptedException {
    String endpoint = args.length > 0 ? args[0] : "http://localhost:8080/limited/memory?clientId=harness";
    int requests = args.length > 1 ? Integer.parseInt(args[1]) : 7;

    HttpClient client = HttpClient.newHttpClient();
    for (int i = 1; i <= requests; i++) {
      HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint)).GET().build();
      HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
      String retryAfter = response.headers().firstValue("Retry-After").orElse("-");
      System.out.printf("#%d status=%d retryAfter=%s body=%s%n", i, response.statusCode(), retryAfter, response.body());
    }
  }
}

