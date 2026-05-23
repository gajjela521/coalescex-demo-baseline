package io.coalescex.baseline.model;

public record BenchmarkResult(
    int concurrency,
    int downstreamCalls,
    int savedDownstreamCalls,
    double reductionPercent,
    long wallClockMs,
    double avgLatencyMs,
    long medianLatencyMs,
    long p95LatencyMs,
    long p99LatencyMs,
    String verdict
) {}
