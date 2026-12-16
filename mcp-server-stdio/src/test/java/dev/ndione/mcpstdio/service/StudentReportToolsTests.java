package dev.ndione.mcpstdio.service;

import dev.ndione.mcpstdio.service.StudentReportTools.GradeEntry;
import dev.ndione.mcpstdio.service.StudentReportTools.Ranking;
import dev.ndione.mcpstdio.service.StudentReportTools.ReportCard;
import dev.ndione.mcpstdio.service.StudentReportTools.StudentScores;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StudentReportToolsTests {

    @TempDir
    Path workdir;

    StudentReportTools tools;

    private final List<GradeEntry> grades = List.of(
            new GradeEntry("CS101", "Introduction to Programming", 92),
            new GradeEntry("MATH201", "Discrete Mathematics", 85),
            new GradeEntry("ENG101", "Academic Writing", 88));

    @BeforeEach
    void setUp() {
        tools = new StudentReportTools(new WorkspaceFiles(workdir.toString()));
    }

    @Test
    void generatesReportCardFile() throws Exception {
        ReportCard card = tools.generateReportCard("s1001", "Alice Martin", "Computer Science", 2, grades);

        assertEquals("S1001", card.studentId());
        assertEquals(88.33, card.average());
        assertEquals("B", card.letter());
        assertEquals("Very good", card.mention());
        assertTrue(Files.readString(Path.of(card.path())).contains("| CS101 | Introduction to Programming | 92 | A |"));
        assertTrue(Path.of(card.path()).startsWith(workdir.toAbsolutePath().normalize()));
    }

    @Test
    void exportThenImportRoundTrips() throws Exception {
        List<GradeEntry> tricky = List.of(new GradeEntry("X1", "Maths, advanced \"II\"", 77));
        Path exported = Path.of(tools.exportGradesCsv("S1001", tricky));
        Path imports = workdir.resolve("imports");
        Files.createDirectories(imports);
        Files.copy(exported, imports.resolve("S1001-grades.csv"));

        assertEquals(tricky, tools.importGradesCsv("S1001-grades.csv"));
    }

    @Test
    void importRejectsBadScoreAndMissingFile() throws Exception {
        Path imports = Files.createDirectories(workdir.resolve("imports"));
        Files.writeString(imports.resolve("bad.csv"), "courseCode,courseName,score\nA,B,abc\n");

        assertThrows(IllegalArgumentException.class, () -> tools.importGradesCsv("bad.csv"));
        assertThrows(IllegalArgumentException.class, () -> tools.importGradesCsv("missing.csv"));
    }

    @Test
    void rejectsPathTraversalInFileNames() {
        assertThrows(IllegalArgumentException.class, () -> tools.importGradesCsv("../secret.csv"));
        assertThrows(IllegalArgumentException.class, () -> tools.importGradesCsv("a/b.csv"));
    }

    @Test
    void ranksStudentsWithTiesAndStatistics() {
        Ranking ranking = tools.rankStudents(List.of(
                new StudentScores("S1", "Ann", List.of(90, 80)),
                new StudentScores("S2", "Bob", List.of(95, 95)),
                new StudentScores("S3", "Cid", List.of(85, 85))));

        assertEquals(List.of("S2", "S1", "S3"),
                ranking.ranking().stream().map(r -> r.studentId()).toList());
        assertEquals(1, ranking.ranking().get(0).rank());
        assertEquals(2, ranking.ranking().get(1).rank());
        assertEquals(2, ranking.ranking().get(2).rank()); // tie with S1 (85.0)
        assertEquals(3, ranking.statistics().count());
        assertEquals(85.0, ranking.statistics().median());
        assertEquals(95.0, ranking.statistics().max());
    }

    @Test
    void validatesInputs() {
        assertThrows(IllegalArgumentException.class, () -> tools.generateReportCard(" ", "A", "P", 1, grades));
        assertThrows(IllegalArgumentException.class, () -> tools.generateReportCard("S1", "A", "P", 1, List.of()));
        assertThrows(IllegalArgumentException.class, () -> tools.rankStudents(List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> tools.exportGradesCsv("S1", List.of(new GradeEntry("A", "B", 120))));
    }

    @Test
    void listsGeneratedFiles() {
        tools.generateReportCard("S1001", "Alice", "CS", 2, grades);
        assertTrue(tools.listGeneratedFiles().contains("report-S1001.md"));
    }
}
