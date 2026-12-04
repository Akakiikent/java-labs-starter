package edu.course.lab07;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class DataAnalyticsTest {

    private List<ProjectTask> makeTasks() {
        List<ProjectTask> tasks = new ArrayList<>();
        tasks.add(new ProjectTask(1, "Логин", "DONE", "backend", 5));
        tasks.add(new ProjectTask(2, "Форма", "TODO", "frontend", 2));
        tasks.add(new ProjectTask(3, "База", "DONE", "backend", 8));
        tasks.add(new ProjectTask(4, "Тесты", "IN_PROGRESS", "qa", 1));
        tasks.add(new ProjectTask(5, "Стили", "TODO", "frontend", 8));
        tasks.add(new ProjectTask(6, "Деплой", "DONE", "backend", 3));
        return tasks;
    }

    private List<Integer> ids(List<ProjectTask> tasks) {
        List<Integer> result = new ArrayList<>();
        for (ProjectTask task : tasks) { // цикл допустим только в тестах
            result.add(task.getId());
        }
        return result;
    }



    @Test
    void filterByStatusSeveralStatuses() {
        assertEquals(List.of(1, 3, 6), ids(DataAnalytics.filterByStatus(makeTasks(), "DONE")));
        assertEquals(List.of(2, 5), ids(DataAnalytics.filterByStatus(makeTasks(), "TODO")));
        assertEquals(List.of(4), ids(DataAnalytics.filterByStatus(makeTasks(), "IN_PROGRESS")));
    }

    @Test
    void filterByUnknownStatusGivesEmptyList() {
        assertTrue(DataAnalytics.filterByStatus(makeTasks(), "CANCELLED").isEmpty());
    }

    @Test
    void filterOnEmptyListGivesEmptyList() {
        assertTrue(DataAnalytics.filterByStatus(new ArrayList<>(), "DONE").isEmpty());
    }



    @Test
    void categoriesAreSortedAndUnique() {
        assertEquals(List.of("backend", "frontend", "qa"),
                DataAnalytics.sortedNormalizedCategories(makeTasks()));
    }

    @Test
    void categoriesAreNormalized() {
        List<ProjectTask> tasks = new ArrayList<>();
        tasks.add(new ProjectTask(1, "A", "TODO", "  Backend ", 1));
        tasks.add(new ProjectTask(2, "B", "TODO", "backend", 1));
        tasks.add(new ProjectTask(3, "C", "TODO", "QA ", 1));
        tasks.add(new ProjectTask(4, "D", "TODO", "qa", 1));
        assertEquals(List.of("backend", "qa"), DataAnalytics.sortedNormalizedCategories(tasks));
    }

    @Test
    void categoriesOfEmptyListAreEmpty() {
        assertTrue(DataAnalytics.sortedNormalizedCategories(new ArrayList<>()).isEmpty());
    }



    @Test
    void countByCategoryGroups() {
        Map<String, Long> counts = DataAnalytics.countByCategory(makeTasks());
        assertEquals(3, counts.size());
        assertEquals(3L, counts.get("backend"));
        assertEquals(2L, counts.get("frontend"));
        assertEquals(1L, counts.get("qa"));
        // порядок ключей закреплён: по алфавиту
        assertEquals(List.of("backend", "frontend", "qa"), new ArrayList<>(counts.keySet()));
    }

    @Test
    void countByCategoryOneElement() {
        List<ProjectTask> tasks = List.of(new ProjectTask(1, "A", "TODO", "qa", 1));
        Map<String, Long> counts = DataAnalytics.countByCategory(tasks);
        assertEquals(1, counts.size());
        assertEquals(1L, counts.get("qa"));
    }

    @Test
    void countByCategoryOnEmptyListIsEmpty() {
        assertTrue(DataAnalytics.countByCategory(new ArrayList<>()).isEmpty());
    }


    @Test
    void maxEffortWithTieTakesSmallerId() {
        // трудоёмкость 8 у задач 3 и 5, должна вернуться задача 3
        Optional<ProjectTask> max = DataAnalytics.findMaxEffort(makeTasks());
        assertTrue(max.isPresent());
        assertEquals(3, max.orElseThrow().getId());
    }

    @Test
    void maxEffortOfEmptyListIsEmptyOptional() {
        Optional<ProjectTask> max = DataAnalytics.findMaxEffort(new ArrayList<>());
        assertFalse(max.isPresent());
    }

    @Test
    void maxEffortOfOneElement() {
        ProjectTask only = new ProjectTask(7, "Одна", "TODO", "qa", 4);
        Optional<ProjectTask> max = DataAnalytics.findMaxEffort(List.of(only));
        assertEquals(only, max.orElseThrow());
    }


    @Test
    void sortedByEffortThenIdWithEqualEfforts() {
        // трудоёмкости: 1, 2, 3, 5, 8, 8; у двух "восьмёрок" порядок по id (3, потом 5)
        List<ProjectTask> sorted = DataAnalytics.sortedByEffortThenId(makeTasks());
        assertEquals(List.of(4, 2, 6, 1, 3, 5), ids(sorted));
    }

    @Test
    void sortedListOfEmptyAndOneElement() {
        assertTrue(DataAnalytics.sortedByEffortThenId(new ArrayList<>()).isEmpty());
        List<ProjectTask> one = List.of(new ProjectTask(1, "A", "TODO", "qa", 1));
        assertEquals(List.of(1), ids(DataAnalytics.sortedByEffortThenId(one)));
    }


    @Test
    void inputListIsNotChanged() {
        List<ProjectTask> tasks = makeTasks();
        List<ProjectTask> copy = new ArrayList<>(tasks);

        DataAnalytics.filterByStatus(tasks, "DONE");
        DataAnalytics.sortedNormalizedCategories(tasks);
        DataAnalytics.countByCategory(tasks);
        DataAnalytics.findMaxEffort(tasks);
        DataAnalytics.sortedByEffortThenId(tasks);
        DataAnalytics.averageEffortByCategory(tasks);

        assertEquals(copy, tasks);
        assertEquals(List.of(1, 2, 3, 4, 5, 6), ids(tasks));
    }



    @Test
    void averageEffortByCategory() {
        Map<String, Double> averages = DataAnalytics.averageEffortByCategory(makeTasks());
        assertEquals(16.0 / 3, averages.get("backend"), 1e-9);
        assertEquals(5.0, averages.get("frontend"), 1e-9);
        assertEquals(1.0, averages.get("qa"), 1e-9);
        assertEquals(List.of("backend", "frontend", "qa"), new ArrayList<>(averages.keySet()));
    }

    @Test
    void averageOnEmptyListIsEmpty() {
        assertTrue(DataAnalytics.averageEffortByCategory(new ArrayList<>()).isEmpty());
    }



    @Test
    void streamIsLazyUntilTerminalOperation() {
        AtomicInteger counter = new AtomicInteger(0);
        Stream<ProjectTask> stream = makeTasks().stream()
                .peek(task -> counter.incrementAndGet())
                .filter(task -> task.getStatus().equals("DONE"));

        assertEquals(0, counter.get());

        List<ProjectTask> result = stream.toList();
        assertEquals(6, counter.get());
        assertEquals(3, result.size());
    }
}
