package io.coalescex.baseline.controller;

import io.coalescex.baseline.model.BenchmarkResult;
import io.coalescex.baseline.model.Quote;
import io.coalescex.baseline.service.QuoteService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

@RestController
public class DemoController {

    private final QuoteService quoteService;
    private final AtomicBoolean benchmarkRunning = new AtomicBoolean(false);

    public DemoController(QuoteService quoteService) {
        this.quoteService = quoteService;
    }

    @GetMapping("/api/quote/{symbol}")
    public Quote getQuote(@PathVariable String symbol) {
        return quoteService.fetchQuote(symbol);
    }

    @GetMapping("/api/benchmark")
    public ResponseEntity<?> benchmark(
            @RequestParam(defaultValue = "50") int concurrency,
            @RequestParam(defaultValue = "AAPL") String symbol) throws InterruptedException {

        if (concurrency < 1 || concurrency > 500) {
            return ResponseEntity.badRequest().body("concurrency must be between 1 and 500");
        }
        if (!benchmarkRunning.compareAndSet(false, true)) {
            return ResponseEntity.status(429).body("Benchmark already running. Please wait a moment.");
        }

        try {
            quoteService.resetStats();

            var ready = new CountDownLatch(concurrency);
            var start = new CountDownLatch(1);
            long[] latencies = new long[concurrency];
            List<Thread> threads = new ArrayList<>(concurrency);

            for (int i = 0; i < concurrency; i++) {
                final int idx = i;
                threads.add(Thread.ofVirtual().start(() -> {
                    ready.countDown();
                    try { start.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                    long t0 = System.currentTimeMillis();
                    quoteService.fetchQuote(symbol);
                    latencies[idx] = System.currentTimeMillis() - t0;
                }));
            }

            ready.await(); // all threads parked and ready
            long wallStart = System.currentTimeMillis();
            start.countDown(); // fire all at once
            for (Thread t : threads) t.join();
            long wallMs = System.currentTimeMillis() - wallStart;

            int downstream = quoteService.getDownstreamCallCount();
            Arrays.sort(latencies);
            double avg = Arrays.stream(latencies).average().orElse(0);
            int saved = concurrency - downstream;
            double pct = Math.round(saved * 1000.0 / concurrency) / 10.0;
            long median = latencies[concurrency / 2];
            long p95    = latencies[Math.min((int)(concurrency * 0.95), concurrency - 1)];
            long p99    = latencies[Math.min((int)(concurrency * 0.99), concurrency - 1)];

            String verdict = downstream >= concurrency
                ? "NO COALESCING — every one of the " + concurrency + " requests hit the backend independently"
                : downstream == 1
                    ? "PERFECT — " + concurrency + " requests → 1 backend call (" + saved + " coalesced)"
                    : "PARTIAL — " + downstream + " backend calls for " + concurrency + " requests (" + saved + " coalesced)";

            return ResponseEntity.ok(new BenchmarkResult(
                concurrency, downstream, saved, pct,
                wallMs, Math.round(avg * 10.0) / 10.0, median, p95, p99, verdict
            ));
        } finally {
            benchmarkRunning.set(false);
        }
    }
}
