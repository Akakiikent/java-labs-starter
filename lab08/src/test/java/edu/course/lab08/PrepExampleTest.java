package edu.course.lab08;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class PrepExampleTest {

    @Test
    void returnsResultsInSubmissionOrder() throws Exception {
        assertEquals(List.of(10, 20, 30), PrepExample.runThreeTasks());
    }
}
