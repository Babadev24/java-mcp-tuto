package dev.ndione.mcpstdio.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GradeUtilityToolsTests {

    private final GradeUtilityTools tools = new GradeUtilityTools();

    @Test
    void calculatesAverageRoundedToTwoDecimals() {
        assertEquals(88.33, tools.calculateAverage(List.of(92, 85, 88)));
    }

    @Test
    void rejectsEmptyOrInvalidScores() {
        assertThrows(IllegalArgumentException.class, () -> tools.calculateAverage(List.of()));
        assertThrows(IllegalArgumentException.class, () -> tools.calculateAverage(List.of(50, 101)));
    }

    @Test
    void convertsScoresToLetters() {
        assertEquals("A", tools.scoreToLetterGrade(90));
        assertEquals("B", tools.scoreToLetterGrade(85));
        assertEquals("C", tools.scoreToLetterGrade(70));
        assertEquals("D", tools.scoreToLetterGrade(60));
        assertEquals("F", tools.scoreToLetterGrade(59));
    }

    @Test
    void rejectsOutOfRangeScore() {
        assertThrows(IllegalArgumentException.class, () -> tools.scoreToLetterGrade(-1));
    }
}
