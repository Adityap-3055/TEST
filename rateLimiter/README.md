# Rate Limiter Demo (In-Memory)

This project exposes two HTTP endpoints:

- `GET /limited/memory` uses an in-memory token-bucket limiter.

Each limiter allows bursts up to **5 requests** and refills continuously
to roughly **5 requests every 10 seconds per client key**.
When the limit is exceeded, the server returns:

- HTTP `429 Too Many Requests`
- `Retry-After` response header
- JSON body with `retryAfterSeconds`

## Client Identity

Pass a client key with `clientId` query parameter:

- `?clientId=alice`

If omitted, remote IP is used.

## Prerequisites

- Java 11+
- Maven 3.8+

## Run the server

```powershell
Set-Location "C:\Users\B15962\ProgPractice\rateLimiter"
mvn exec:java
```

Optional env vars:

- `PORT` (default `8080`)

## Quick demo: the limiter + 429

```powershell
1..7 | ForEach-Object { Invoke-WebRequest "http://localhost:8080/limited/memory?clientId=alice" -UseBasicParsing }
```

The first burst is typically `200`, then responses become `429` until enough tokens refill.

## Optional harness

Use the included harness to print status codes and headers:

```powershell
mvn -Dexec.mainClass=demo.DemoHarness exec:java
```

## Run tests (429 + Retry-After)

```powershell
mvn test
```

