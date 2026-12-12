package edu.course.lab08;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;

class FileRecordCounterTest {

    private static Path write(Path dir, String name, String text) throws IOException {
        return Files.writeString(dir.resolve(name), text);
    }

    private static void deleteAll(Path dir, List<Path> files) throws IOException {
        for (Path f : files) {
            Files.deleteIfExists(f);
        }
        Files.deleteIfExists(dir);
    }

    @Test
    void validRecordsAreCounted() {
        assertTrue(FileRecordCounter.isValidRecord("1;Ivan"));
        assertTrue(FileRecordCounter.isValidRecord("42;a;b"));
        assertFalse(FileRecordCounter.isValidRecord(""));
        assertFalse(FileRecordCounter.isValidRecord("Ivan"));
        assertFalse(FileRecordCounter.isValidRecord("x;Ivan"));
        assertFalse(FileRecordCounter.isValidRecord("1;"));
    }

    @Test
    void countsOnlyCorrectLines() throws Exception {
        Path dir = Files.createTempDirectory("lab08");
        Path file = write(dir, "a.txt", "1;Ivan\n\nbad line\n2;Anna\n3;\n");
        try {
            assertEquals(2, FileRecordCounter.countValidRecords(file));
        } finally {
            deleteAll(dir, List.of(file));
        }
    }

    @Test
    void severalFilesConcurrentlyWithOneMissing() throws Exception {
        Path dir = Files.createTempDirectory("lab08");
        Path a = write(dir, "a.txt", "1;a\n2;b\n3;c\n");
        Path b = write(dir, "b.txt", "");
        Path missing = dir.resolve("missing.txt");
        Path c = write(dir, "c.txt", "1;x\nбрак\n");
        List<Path> files = List.of(a, b, missing, c);

        BatchProcessor<Path, Integer> processor = new BatchProcessor<>();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<TaskResult<Integer>> results =
                    processor.processConcurrently(files, FileRecordCounter::countValidRecords, executor);

            assertEquals(4, results.size());
            assertEquals(3, results.get(0).value());
            assertEquals(0, results.get(1).value());
            assertFalse(results.get(2).isSuccess());
            assertTrue(results.get(2).error() instanceof IOException);
            assertEquals(1, results.get(3).value());
        } finally {
            executor.shutdown();
            List<Path> toDelete = new ArrayList<>(files);
            deleteAll(dir, toDelete);
        }
    }
}
