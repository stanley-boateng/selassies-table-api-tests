package com.amalitech.selassiestable.apitests.support;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Runs calls at the same moment: each waits behind one start gate on its own virtual thread,
 * and the gate opens once all are waiting to go.
 */
public final class SimultaneousCalls {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private SimultaneousCalls() {
    }

    /** Runs the calls together and returns their results in the order the calls were given. */
    public static <T> List<T> run(List<Callable<T>> calls) {
        CountDownLatch startGate = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<T>> futures = calls.stream()
                    .map(call -> executor.submit(behind(startGate, call)))
                    .toList();
            startGate.countDown();
            return futures.stream().map(SimultaneousCalls::resultOf).toList();
        }
    }

    private static <T> Callable<T> behind(CountDownLatch startGate, Callable<T> call) {
        return () -> {
            startGate.await();
            return call.call();
        };
    }

    private static <T> T resultOf(Future<T> future) {
        try {
            return future.get(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for a simultaneous call", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("A simultaneous call failed", e.getCause());
        } catch (TimeoutException e) {
            throw new IllegalStateException(
                    "A simultaneous call did not finish within " + TIMEOUT, e);
        }
    }
}
