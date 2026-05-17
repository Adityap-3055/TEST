# Eureka Practise Demo

This project demonstrates:

1. **Service Registry** — A central Eureka server that all services register with on startup
2. **Heartbeat** — Services send lease-renewal pings every 5 seconds so the registry knows they are alive
3. **Service Discovery** — A consumer (`demo-client`) looks up `demo-service` by name (not IP) and calls it

## Architecture

```
┌──────────────────────────────────────────────────────────┐
│                    Eureka Server :8761                   │
│              (Service Registry Dashboard)                │
│                                                          │
│  Registered:  DEMO-SERVICE  |  DEMO-CLIENT               │
└────────────┬─────────────────────────┬───────────────────┘
             │ register + heartbeat    │ register + heartbeat
             ▼                         ▼
   ┌─────────────────┐       ┌──────────────────────┐
   │  demo-service   │◄──────│     demo-client       │
   │    :8081        │  HTTP │       :8082            │
   │ /api/message    │       │ /api/consume           │
   └─────────────────┘       │ /api/discover/{name}  │
                             └──────────────────────┘
```

## Project Structure

- `eureka-server`: Eureka registry dashboard on port `8761`
- `demo-service`: Provider service registering itself on port `8081`
- `demo-client`: Consumer service on port `8082` that discovers and calls `demo-service`

## Prerequisites

- Java 17+ (Zulu 21 recommended)
- Maven 3.9+

## One-time Setup (Corporate Network / Custom JVM Trust)

The corporate CA certs must be trusted by the JVM. Run this **once** in PowerShell (no admin required):

```powershell
$javaHome = "C:\Program Files\Zulu\zulu-21"
$keytool = "$javaHome\bin\keytool.exe"
$localCacerts = "$env:USERPROFILE\.m2\local-cacerts"
$tmpDir = "$env:TEMP\win-certs"

Copy-Item "$javaHome\lib\security\cacerts" $localCacerts -Force
New-Item -ItemType Directory -Path $tmpDir -Force | Out-Null

foreach ($cert in (Get-ChildItem Cert:\LocalMachine\Root)) {
    $alias = $cert.Thumbprint.ToLower()
    $certPath = "$tmpDir\$alias.cer"
    [System.IO.File]::WriteAllBytes($certPath, $cert.Export([System.Security.Cryptography.X509Certificates.X509ContentType]::Cert))
    & $keytool -importcert -noprompt -keystore $localCacerts -storepass changeit -alias $alias -file $certPath 2>&1 | Out-Null
}
Write-Host "Done"
```

Then set this in every terminal before running Maven:

```powershell
$env:MAVEN_OPTS = "-Djavax.net.ssl.trustStore=$env:USERPROFILE\.m2\local-cacerts -Djavax.net.ssl.trustStorePassword=changeit"
```

## Build

```powershell
$env:MAVEN_OPTS = "-Djavax.net.ssl.trustStore=$env:USERPROFILE\.m2\local-cacerts -Djavax.net.ssl.trustStorePassword=changeit"
mvn -s settings-local.xml clean package -DskipTests
```

## Run (3 terminals)

> Set `$env:MAVEN_OPTS` as above in **each** terminal before running.

---

### STEP 1 — Start the Service Registry (Eureka Server)

Open **Terminal 1** and run:

```powershell
$env:MAVEN_OPTS = "-Djavax.net.ssl.trustStore=$env:USERPROFILE\.m2\local-cacerts -Djavax.net.ssl.trustStorePassword=changeit"
cd C:\Users\B15962\ProgPractice\EurekaPractise\EurekaPractise
mvn -s settings-local.xml -pl eureka-server spring-boot:run
```

**What to observe:**
- Wait until you see: `Started EurekaServerApplication`
- Open browser → `http://localhost:8761`
- The Eureka dashboard loads — no services registered yet
- This is the **Service Registry** — the central phone book for all microservices

---

### STEP 2 — Register a Provider Service (demo-service)

Open **Terminal 2** and run:

```powershell
$env:MAVEN_OPTS = "-Djavax.net.ssl.trustStore=$env:USERPROFILE\.m2\local-cacerts -Djavax.net.ssl.trustStorePassword=changeit"
cd C:\Users\B15962\ProgPractice\EurekaPractise\EurekaPractise
mvn -s settings-local.xml -pl demo-service spring-boot:run
```

**What to observe:**
- Wait until you see: `Started DemoServiceApplication`
- Refresh `http://localhost:8761` — **DEMO-SERVICE** now appears under "Instances currently registered"
  → This proves **Service Registration** working
- In the logs, look for lines like:
  ```
  DiscoveryClient_DEMO-SERVICE/demo-service:8081 - registration status: 204
  ```
  → This is the **initial registration** with the registry
- Every 5 seconds the service sends a **heartbeat** (lease renewal). In logs:
  ```
  DiscoveryClient_DEMO-SERVICE - Re-registering apps/DEMO-SERVICE
  ```
- Call the service directly (bypass discovery):
  ```
  http://localhost:8081/api/message
  ```
  Expected JSON:
  ```json
  {
    "service": "demo-service",
    "instanceId": "demo-service:8081",
    "host": "...",
    "port": "8081",
    "timestamp": "...",
    "message": "Hello from demo-service"
  }
  ```

---

### STEP 3 — Discover and Consume the Service (demo-client)

Open **Terminal 3** and run:

```powershell
$env:MAVEN_OPTS = "-Djavax.net.ssl.trustStore=$env:USERPROFILE\.m2\local-cacerts -Djavax.net.ssl.trustStorePassword=changeit"
cd C:\Users\B15962\ProgPractice\EurekaPractise\EurekaPractise
mvn -s settings-local.xml -pl demo-client spring-boot:run
```

**What to observe:**
- Wait until you see: `Started DemoClientApplication`
- Refresh `http://localhost:8761` — **DEMO-CLIENT** also appears
  → Both services are registered

#### 3a) Demonstrate Service Discovery

Open in browser or use curl:

```
http://localhost:8082/api/discover/demo-service
```

Expected response — lists all live instances of `demo-service` from the registry:
```json
{
  "service": "demo-service",
  "instanceCount": 1,
  "instances": [
    {
      "instanceId": "demo-service:8081",
      "serviceId": "DEMO-SERVICE",
      "host": "10.x.x.x",
      "port": 8081,
      "uri": "http://10.x.x.x:8081",
      "secure": false
    }
  ]
}
```
→ The client **asked the registry** "where is demo-service?" — no hardcoded IP needed.

#### 3b) Demonstrate Service-to-Service Call via Discovery

```
http://localhost:8082/api/consume
```

Expected response — routed to `demo-service` by name using load-balanced discovery:
```json
{
  "service": "demo-service",
  "instanceId": "demo-service:8081",
  "host": "...",
  "port": "8081",
  "timestamp": "...",
  "message": "Hello from demo-service"
}
```
→ `demo-client` called `http://demo-service/api/message` — Eureka resolved the name to the real host/port.

---

### STEP 4 — Demonstrate Heartbeat (Service Deregistration)

1. **Leave `http://localhost:8761` open in browser**
2. Press **Ctrl+C** in Terminal 2 to **stop demo-service**
3. Refresh the Eureka dashboard every few seconds
4. After ~15–30 seconds, **DEMO-SERVICE** disappears from the registry
   → Its heartbeats stopped → registry evicted it after the `lease-expiration-duration` (15s)
5. Now call the consume endpoint again:
   ```
   http://localhost:8082/api/consume
   ```
   → It will fail with an error — no instances available in the registry
6. Restart demo-service (re-run Terminal 2 command)
7. Refresh Eureka — **DEMO-SERVICE** re-appears within seconds
   → Demonstrates **self-healing** registration

## Verify the Three Concepts — Summary Table

| Concept | How to See It | URL / Log |
|---|---|---|
| **Service Registry** | Eureka dashboard shows registered services | `http://localhost:8761` |
| **Heartbeat** | Stop a service → it disappears from dashboard after 15s | Eureka dashboard |
| **Service Discovery (lookup)** | Client asks registry for instances by name | `http://localhost:8082/api/discover/demo-service` |
| **Service Discovery (call)** | Client calls service by name, not IP | `http://localhost:8082/api/consume` |
| **Direct service call** | Call provider directly (no discovery) | `http://localhost:8081/api/message` |

