package edu.course.lab07;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class DataAnalytics {

    public static List<ProjectTask> filterByStatus(List<ProjectTask> tasks, String status) {
        return tasks.stream()
                .filter(task -> task.getStatus().equals(status))
                .toList();
    }


    public static List<String> sortedNormalizedCategories(List<ProjectTask> tasks) {
        return tasks.stream()
                .map(ProjectTask::getCategory)
                .map(category -> category.trim().toLowerCase(Locale.ROOT))
                .distinct()
                .sorted()
                .toList();
    }

    public static Map<String, Long> countByCategory(List<ProjectTask> tasks) {
        return tasks.stream()
                .collect(Collectors.groupingBy(
                        ProjectTask::getCategory,
                        TreeMap::new,
                        Collectors.counting()));
    }


    public static Optional<ProjectTask> findMaxEffort(List<ProjectTask> tasks) {
        return tasks.stream()
                .max(Comparator.comparingInt(ProjectTask::getEffort)
                        .thenComparing(Comparator.comparingInt(ProjectTask::getId).reversed()));
    }

    public static List<ProjectTask> sortedByEffortThenId(List<ProjectTask> tasks) {
        return tasks.stream()
                .sorted(Comparator.comparingInt(ProjectTask::getEffort)
                        .thenComparingInt(ProjectTask::getId))
                .toList();
    }

    public static Map<String, Double> averageEffortByCategory(List<ProjectTask> tasks) {
        return tasks.stream()
                .collect(Collectors.groupingBy(
                        ProjectTask::getCategory,
                        TreeMap::new,
                        Collectors.averagingInt(ProjectTask::getEffort)));
    }
}
