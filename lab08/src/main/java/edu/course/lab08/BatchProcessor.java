package edu.course.lab08;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

/**
 * Обрабатывает список входных элементов: по одному (последовательно)
 * или через ExecutorService (конкурентно).
 * Результат всегда в том же порядке, что и вход.
 * Ошибка одного элемента не мешает остальным.
 */
public final class BatchProcessor<T, R> {

    public List<TaskResult<R>> processSequentially(
            List<T> inputs,
            TaskFunction<T, R> function) {
        Objects.requireNonNull(inputs, "inputs");
        Objects.requireNonNull(function, "function");

        List<TaskResult<R>> results = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            try {
                R value = function.apply(inputs.get(i));
                results.add(TaskResult.success(i, value));
            } catch (Exception e) {
                results.add(TaskResult.failure(i, e));
            }
        }
        return results;
    }

    public List<TaskResult<R>> processConcurrently(
            List<T> inputs,
            TaskFunction<T, R> function,
            ExecutorService executor) throws InterruptedException {
        Objects.requireNonNull(inputs, "inputs");
        Objects.requireNonNull(function, "function");
        Objects.requireNonNull(executor, "executor");


        List<T> snapshot = new ArrayList<>(inputs);
        List<Future<R>> futures = new ArrayList<>();
        try {
            for (T input : snapshot) {
                Callable<R> task = () -> function.apply(input);
                futures.add(executor.submit(task));
            }
            List<TaskResult<R>> results = new ArrayList<>();
            for (int i = 0; i < futures.size(); i++) {
                try {
                    results.add(TaskResult.success(i, futures.get(i).get()));
                } catch (ExecutionException e) {
                    results.add(TaskResult.failure(i, unwrap(e)));
                }
            }
            return results;
        } catch (InterruptedException | RuntimeException e) {
            for (Future<R> future : futures) {
                future.cancel(true);
            }
            throw e;
        }
    }

    /** Достает настоящую ошибку из ExecutionException. */
    private static Exception unwrap(ExecutionException e) {
        Throwable cause = e.getCause();
        if (cause instanceof Exception) {
            return (Exception) cause;
        }
        return e;
    }
}
