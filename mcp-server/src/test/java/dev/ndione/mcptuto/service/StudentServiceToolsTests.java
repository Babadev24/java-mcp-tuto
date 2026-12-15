package dev.ndione.mcptuto.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StudentServiceToolsTests {

    private final StudentServiceTools tools = new StudentServiceTools();

    @Test
    void returnsProfileForStudentIdIgnoringCaseAndSurroundingSpaces() {
        assertEquals(
                new StudentServiceTools.StudentProfile("S1001", "Alice Martin", "Computer Science", 2),
                tools.getStudentProfile(" s1001 ")
        );
    }

    @Test
    void returnsFakeGradesAndCoursesForStudent() {
        assertEquals(3, tools.getGrades("S1001").size());
        assertEquals(2, tools.getCourses("S1001").size());
        assertEquals(92, tools.getGrades("S1001").get(0).score());
    }

    @Test
    void rejectsUnknownOrBlankStudentIds() {
        assertThrows(IllegalArgumentException.class, () -> tools.getStudentProfile("S9999"));
        assertThrows(IllegalArgumentException.class, () -> tools.getGrades(" "));
        assertThrows(IllegalArgumentException.class, () -> tools.getCourses(null));
    }
}
