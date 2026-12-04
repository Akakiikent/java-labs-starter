package edu.course.lab07;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class StringProcessorTest {

    private List<String> makeWords() {
        List<String> words = new ArrayList<>();
        words.add("java");
        words.add("");
        words.add("git");
        words.add("maven");
        words.add("api");
        return words;
    }

    @Test
    void returnsNonEmptyUpperCaseSortedByLengthThenAlphabet() {
        List<String> result = StringProcessor.nonEmptyUpperSorted(makeWords());
        assertEquals(List.of("API", "GIT", "JAVA", "MAVEN"), result);
    }

    @Test
    void doesNotChangeOriginalList() {
        List<String> original = makeWords();
        List<String> copy = new ArrayList<>(original);
        StringProcessor.nonEmptyUpperSorted(original);
        assertEquals(copy, original);
    }

    @Test
    void emptyListGivesEmptyResult() {
        assertTrue(StringProcessor.nonEmptyUpperSorted(new ArrayList<>()).isEmpty());
    }

    @Test
    void onlyEmptyStringsGiveEmptyResult() {
        List<String> words = List.of("", "");
        assertTrue(StringProcessor.nonEmptyUpperSorted(words).isEmpty());
    }

    @Test
    void sameLengthIsSortedAlphabetically() {
        List<String> words = List.of("cc", "bb", "aa");
        assertEquals(List.of("AA", "BB", "CC"), StringProcessor.nonEmptyUpperSorted(words));
    }
}
