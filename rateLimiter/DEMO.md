# Step-by-Step Demo: In-Memory Rate Limiting

Use this guide to demonstrate the project from start to finish on Windows PowerShell.

## 1) Prerequisites

Make sure you have:

- Java 11+
- Maven 3.8+

## 2) Start the server

Open PowerShell in the project root and run:

```powershell
Set-Location "C:\Users\B15962\ProgPractice\rateLimiter"
mvn exec:java
```

You should see the app start on `http://localhost:8080`.

## 3) Test the in-memory limiter

This endpoint uses the in-memory token bucket limiter:

- URL: `GET /limited/memory`
- Example client key: `clientId=alice`

Run several requests in a row:

```powershell
1..7 | ForEach-Object { Invoke-WebRequest "http://localhost:8080/limited/memory?clientId=alice" -UseBasicParsing }
```

### What to observe

- The first few requests should succeed with `200 OK`
- After the burst is exhausted, the server should return `429 Too Many Requests`
- The `Retry-After` header should appear on the `429` response

## 4) Use the demo harness for clearer output

If you want a cleaner readout of status codes and headers, run:

```powershell
mvn -Dexec.mainClass=demo.DemoHarness exec:java
```

## 5) Run the automated tests

The tests verify the `429` response and `Retry-After` header behavior:

```powershell
mvn test
```

## 6) Suggested demo script

If you want to present it live, use this flow:

1. Start the app with `mvn exec:java`.
2. Hit `/limited/memory` a few times and show `200`, then `429`.
3. Run `mvn test` to show the behavior is covered automatically.

## 7) Troubleshooting

- If you do not see `429`, wait for the refill period and try again.
- If the app does not start, verify you are running commands from the project root.

