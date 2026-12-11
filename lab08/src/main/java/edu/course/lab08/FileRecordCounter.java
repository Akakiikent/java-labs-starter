package edu.course.lab08;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Направление «Программная инженерия»: читает текстовый файл и считает корректные записи.
 * Корректная запись - строка вида "число;текст", например "1;Иван".
 * Пустые и неправильные строки не считаются.
 * Если файл не удалось прочитать, метод бросает IOException.
 */
public final class FileRecordCounter {

    private FileRecordCounter() {
    }

    public static int countValidRecords(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        int count = 0;
        for (String line : lines) {
            if (isValidRecord(line)) {
                count++;
            }
        }
        return count;
    }

    static boolean isValidRecord(String line) {
        return line.matches("\\d+;.+");
    }
}
