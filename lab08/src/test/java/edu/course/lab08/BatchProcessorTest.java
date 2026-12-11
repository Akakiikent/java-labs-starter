package edu.course.lab08;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class BatchProcessorTest {

    private final BatchProcessor<Integer, Integer> processor = new BatchProcessor<>();

    private static List<Integer> values(List<TaskResult<Integer>> results) {
        List<Integer> list = new ArrayList<>();
        for (TaskResult<Integer> r : results) {
            list.add(r.value());
        }
        return list;
    }
    @Test
    void sequentialEmptyInput() {
        assertTrue(processor.processSequentially(List.of(), x -> x).isEmpty());
    }

    @Test
    void sequentialKeepsOrderAndIndexes() {
        List<TaskResult<Integer>> results = processor.processSequentially(List.of(1, 2, 3), x -> x * 10);
        assertEquals(List.of(10, 20, 30), values(results));
        for (int i = 0; i < results.size(); i++) {
            assertEquals(i, results.get(i).index());
            assertTrue(results.get(i).isSuccess());
        }
    }

    @Test
    void sequentialOneErrorDoesNotRemoveOthers() {
        List<TaskResult<Integer>> results = processor.processSequentially(List.of(1, 0, 3), x -> 6 / x);
        assertEquals(3, results.size());
        assertTrue(results.get(0).isSuccess());
        assertEquals(6, results.get(0).value());
        assertFalse(results.get(1).isSuccess());
        assertTrue(results.get(1).error() instanceof ArithmeticException);
        assertEquals(1, results.get(1).index());
        assertTrue(results.get(2).isSuccess());
        assertEquals(2, results.get(2).value());
    }

    @Test
    void sequentialCheckedExceptionBecomesFailure() {
        List<TaskResult<Integer>> results = processor.processSequentially(List.of(1), x -> {
            throw new IOException("disk");
        });
        assertTrue(results.get(0).error() instanceof IOException);
    }

    @Test
    void sequentialDoesNotChangeInput() {
        List<Integer> input = new ArrayList<>(List.of(3, 1, 2));
        processor.processSequentially(input, x -> x + 1);
        assertEquals(List.of(3, 1, 2), input);
    }
    @Test
    void concurrentEmptyInput() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            assertTrue(processor.processConcurrently(List.of(), x -> x, executor).isEmpty());
        } finally {
            executor.shutdown();
        }
    }

    @Test
    void concurrentSeveralSuccessfulTasks() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<TaskResult<Integer>> results =
                    processor.processConcurrently(List.of(1, 2, 3, 4, 5), x -> x * x, executor);
            assertEquals(List.of(1, 4, 9, 16, 25), values(results));
            for (int i = 0; i < results.size(); i++) {
                assertEquals(i, results.get(i).index());
            }
        } finally {
            executor.shutdown();
        }
    }

    @Test
    void concurrentKeepsOrderWhenTasksFinishInDifferentOrder() throws Exception {
        CountDownLatch lastDone = new CountDownLatch(1);
        TaskFunction<Integer, Integer> function = x -> {
            if (x == 0) {
                if (!lastDone.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("timeout");
                }
            }
            if (x == 2) {
                lastDone.countDown();
            }
            return x;
        };
        ExecutorService executor = Executors.newFixedThreadPool(3);
        try {
            List<TaskResult<Integer>> results =
                    processor.processConcurrently(List.of(0, 1, 2), function, executor);
            assertEquals(List.of(0, 1, 2), values(results));
        } finally {
            executor.shutdown();
        }
    }

    @Test
    void concurrentOneErrorDoesNotRemoveOthers() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<TaskResult<Integer>> results =
                    processor.processConcurrently(List.of(1, 0, 3), x -> 6 / x, executor);
            assertEquals(3, results.size());
            assertTrue(results.get(0).isSuccess());
            assertEquals(6, results.get(0).value());
            assertFalse(results.get(1).isSuccess());
            assertTrue(results.get(1).error() instanceof ArithmeticException);
            assertTrue(results.get(2).isSuccess());
            assertEquals(2, results.get(2).value());
        } finally {
            executor.shutdown();
        }
    }

    @Test
    void concurrentCheckedExceptionKeepsOriginalType() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<TaskResult<Integer>> results = processor.processConcurrently(List.of(1, 2), x -> {
                if (x == 2) {
                    throw new IOException("no file");
                }
                return x;
            }, executor);
            assertTrue(results.get(0).isSuccess());
            assertTrue(results.get(1).error() instanceof IOException);
        } finally {
            executor.shutdown();
        }
    }

    @Test
    void concurrentDoesNotChangeInput() throws Exception {
        List<Integer> input = new ArrayList<>(List.of(3, 1, 2));
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            processor.processConcurrently(input, x -> x + 1, executor);
        } finally {
            executor.shutdown();
        }
        assertEquals(List.of(3, 1, 2), input);
    }

    @Test
    void sequentialAndConcurrentGiveSameValues() throws Exception {
        List<Integer> input = List.of(5, 4, 3, 2, 1);
        ExecutorService executor = Executors.newFixedThreadPool(3);
        try {
            assertEquals(
                    values(processor.processSequentially(input, x -> x * 2)),
                    values(processor.processConcurrently(input, x -> x * 2, executor)));
        } finally {
            executor.shutdown();
        }
    }
    @Test
    void processorDoesNotShutDownExecutor() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            processor.processConcurrently(List.of(1, 2), x -> x, executor);
            assertFalse(executor.isShutdown());
            assertEquals(List.of(7), values(processor.processConcurrently(List.of(7), x -> x, executor)));
        } finally {
            executor.shutdown();
        }
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        assertTrue(executor.isShutdown());
    }
    @Test
    void interruptedExceptionIsNotSwallowedAndTasksAreCancelled() throws Exception {
        CountDownLatch neverReleased = new CountDownLatch(1);
        CountDownLatch taskWasInterrupted = new CountDownLatch(1);
        CountDownLatch taskStarted = new CountDownLatch(1);
        TaskFunction<Integer, Integer> function = x -> {
            taskStarted.countDown();
            try {
                neverReleased.await();
            } catch (InterruptedException e) {
                taskWasInterrupted.countDown();
                throw e;
            }
            return x;
        };
        ExecutorService executor = Executors.newFixedThreadPool(1);
        Thread testThread = Thread.currentThread();
        Thread interrupter = new Thread(() -> {
            try {
                taskStarted.await();
            } catch (InterruptedException e) {
                return;
            }
            testThread.interrupt();
        });
        try {
            interrupter.start();
            assertThrows(InterruptedException.class,
                    () -> processor.processConcurrently(List.of(1), function, executor));
            assertTrue(taskWasInterrupted.await(5, TimeUnit.SECONDS));
            assertFalse(executor.isShutdown());
        } finally {
            interrupter.join();
            Thread.interrupted();
            executor.shutdown();
        }
    }
    @Test
    void worksWithVirtualThreadPerTaskExecutor() throws Exception {
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<TaskResult<Integer>> results =
                    processor.processConcurrently(List.of(1, 2, 3, 4), x -> x + 100, executor);
            assertEquals(List.of(101, 102, 103, 104), values(results));
        }
    }
}
