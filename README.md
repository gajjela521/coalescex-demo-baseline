# CoalesceX Demo — Baseline (Without Request Coalescing)

**Live proof of the thundering-herd problem.** This app simulates a production service where every concurrent request independently hits the backend (database or external API). Compare its benchmark results side-by-side with the [CoalesceX demo](https://github.com/gajjela521/coalescex-demo) to see the difference one library makes.

[![Deploy on Railway](https://railway.com/button.svg)](https://railway.com/template/new?repo=https%3A%2F%2Fgithub.com%2Fgajjela521%2Fcoalescex-demo-baseline)

---

## What It Does

Fires **N concurrent Virtual Thread requests** for the same resource key (e.g. `AAPL`) and counts how many times the backend was actually called. Without coalescing, the answer is always **N**.

| Metric | Baseline (this app) | With CoalesceX |
|--------|--------------------|--------------------|
| Backend calls for 50 concurrent requests | **50** | **1** |
| Backend load reduction | 0% | **98%** |
| Code change required | — | 3 lines |

---

## Live Benchmark API

```
GET /api/benchmark?concurrency=50&symbol=AAPL
```

Example response:
```json
{
  "concurrency": 50,
  "downstreamCalls": 50,
  "savedDownstreamCalls": 0,
  "reductionPercent": 0.0,
  "wallClockMs": 207,
  "avgLatencyMs": 202.4,
  "medianLatencyMs": 202,
  "p95LatencyMs": 208,
  "p99LatencyMs": 211,
  "verdict": "NO COALESCING — every one of the 50 requests hit the backend independently"
}
```

```
GET /api/quote/{symbol}   — single quote fetch (200 ms simulated latency)
GET /                     — interactive benchmark UI
```

---

## Running Locally

Requirements: Java 21+, Maven 3.9+

```bash
git clone https://github.com/gajjela521/coalescex-demo-baseline.git
cd coalescex-demo-baseline
mvn spring-boot:run
# open http://localhost:8080
```

---

## Deploying to Railway

1. Click **Deploy on Railway** above
2. Connect your GitHub account
3. Done — the app is live in ~2 minutes

The `PORT` environment variable is automatically injected by Railway. Virtual threads are enabled by default (`spring.threads.virtual.enabled=true`).

---

## The Fix

Switch to the [coalescex-demo](https://github.com/gajjela521/coalescex-demo) repo to see the same app with CoalesceX added — 3 lines of code, 98% backend load reduction.

The library: [github.com/gajjela521/CoalesceX](https://github.com/gajjela521/CoalesceX) · [Maven Central](https://central.sonatype.com/artifact/io.github.gajjela521/coalescex)

```xml
<dependency>
    <groupId>io.github.gajjela521</groupId>
    <artifactId>coalescex</artifactId>
    <version>1.2.0</version>
</dependency>
```

---

## License

Apache 2.0 — see [LICENSE](../CoalesceX/LICENSE)
