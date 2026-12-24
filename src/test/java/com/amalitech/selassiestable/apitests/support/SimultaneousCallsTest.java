package com.amalitech.selassiestable.apitests.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SimultaneousCallsTest {

    private static final int CALLS = 10;
    private static final long BARRIER_WAIT_SECONDS = 5;

    @Test
    void run_returnsEveryResult_inTheOrderTheCallsWereGiven() {
        List<Callable<Integer>> calls = IntStream.range(0, CALLS)
                .<Callable<Integer>>mapToObj(i -> () -> i)
                .toList();

        List<Integer> result = SimultaneousCalls.run(calls);

        assertEquals(IntStream.range(0, CALLS).boxed().toList(), result);
    }

    @Test
    void run_hasEveryCallRunningAtOnce() {
        // The barrier only opens when all calls wait on it together; run one after another,
        // the first call would time out.
        CyclicBarrier allTogether = new CyclicBarrier(CALLS);
        List<Callable<Integer>> calls = IntStream.range(0, CALLS)
                .<Callable<Integer>>mapToObj(i -> () ->
                        allTogether.await(BARRIER_WAIT_SECONDS, TimeUnit.SECONDS))
                .toList();

        List<Integer> result = SimultaneousCalls.run(calls);

        assertEquals(CALLS, result.size());
    }

    @Test
    void run_failsWithTheCause_whenACallFails() {
        IOException failure = new IOException("connection reset");
        List<Callable<Integer>> calls = List.of(() -> {
            throw failure;
        });

        IllegalStateException result =
                assertThrows(IllegalStateException.class, () -> SimultaneousCalls.run(calls));

        assertSame(failure, result.getCause());
    }
}
