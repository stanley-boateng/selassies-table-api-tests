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
 * Runs calls at the same moment: each call starts on its own virtual thread, reports ready, and
 * waits behind one start gate; the gate opens only once every call is waiting.
 */
public final class SimultaneousCalls {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private SimultaneousCalls() {
    }

    /** Runs the calls together and returns their results in the order the calls were given. */
    public static <T> List<T> run(List<Callable<T>> calls) {
        CountDownLatch ready = new CountDownLatch(calls.size());
        CountDownLatch startGate = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<T>> futures = calls.stream()
                    .map(call -> executor.submit(behind(ready, startGate, call)))
                    .toList();
            awaitAllReady(ready, executor);
            startGate.countDown();
            return futures.stream().map(future -> resultOf(future, executor)).toList();
        }
    }

    private static <T> Callable<T> behind(CountDownLatch ready, CountDownLatch startGate,
                                          Callable<T> call) {
        return () -> {
            ready.countDown();
            startGate.await();
            return call.call();
        };
    }

    private static void awaitAllReady(CountDownLatch ready, ExecutorService executor) {
        try {
            if (!ready.await(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)) {
                executor.shutdownNow();
                throw new IllegalStateException("Calls were not all ready within " + TIMEOUT);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
            throw new IllegalStateException("Interrupted while waiting for calls to be ready", e);
        }
    }

    private static <T> T resultOf(Future<T> future, ExecutorService executor) {
        try {
            return future.get(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
            throw new IllegalStateException("Interrupted while waiting for a simultaneous call", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("A simultaneous call failed", e.getCause());
        } catch (TimeoutException e) {
            // Stops the remaining calls, so closing the executor does not wait for them too.
            executor.shutdownNow();
            throw new IllegalStateException(
                    "A simultaneous call did not finish within " + TIMEOUT, e);
        }
    }
}
