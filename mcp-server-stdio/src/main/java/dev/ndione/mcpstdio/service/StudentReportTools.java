package dev.ndione.mcpstdio.service;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Student data tools running locally over stdio: report card generation, CSV export/import
 * and class ranking. The student data itself comes from the SSE server (the LLM passes it in).
 */
@Component
public class StudentReportTools {

    private final WorkspaceFiles workspace;

    public StudentReportTools(WorkspaceFiles workspace) {
        this.workspace = workspace;
    }

    public record GradeEntry(String courseCode, String courseName, int score) {
    }

    public record StudentScores(String studentId, String name, List<Integer> scores) {
    }

    public record ReportCard(String studentId, String fileName, String path, double average,
                             String letter, String mention, String content) {
    }

    public record RankedStudent(int rank, String studentId, String name, double average, String letter) {
    }

    public record Statistics(int count, double mean, double median, double standardDeviation,
                             double min, double max) {
    }

    public record Ranking(List<RankedStudent> ranking, Statistics statistics) {
    }

    @Tool(name = "generate_report_card", description = "Generate a student's report card as a Markdown file "
            + "(course table with letter grades, average, overall letter and mention). Returns the file path and content.")
    public ReportCard generateReportCard(
            @ToolParam(description = "The student's ID, for example S1001") String studentId,
            @ToolParam(description = "The student's full name") String studentName,
            @ToolParam(description = "The student's program, for example Computer Science") String program,
            @ToolParam(description = "The year of study") int year,
            @ToolParam(description = "The student's course grades") List<GradeEntry> grades) {
        String id = requireId(studentId);
        requireGrades(grades);
        double average = average(grades.stream().map(GradeEntry::score).toList());
        String letter = GradeUtilityTools.letterFor(average);
        String mention = mentionFor(average);

        StringBuilder md = new StringBuilder();
        md.append("# Report card - ").append(studentName).append(" (").append(id).append(")\n\n")
                .append("- Program: ").append(program).append('\n')
                .append("- Year: ").append(year).append('\n')
                .append("- Date: ").append(LocalDate.now()).append("\n\n")
                .append("| Code | Course | Score | Letter |\n|---|---|---|---|\n");
        for (GradeEntry g : grades) {
            md.append("| ").append(g.courseCode()).append(" | ").append(g.courseName()).append(" | ")
                    .append(g.score()).append(" | ").append(GradeUtilityTools.letterFor(g.score())).append(" |\n");
        }
        md.append("\n**Average: ").append(average).append("/100 (").append(letter).append(")**\n\n")
                .append("**Mention: ").append(mention).append("**\n");

        String fileName = "report-" + id + ".md";
        Path file = workspace.write(WorkspaceFiles.REPORTS, fileName, md.toString());
        return new ReportCard(id, fileName, file.toString(), average, letter, mention, md.toString());
    }

    @Tool(name = "export_grades_csv", description = "Export a student's grades to a CSV file "
            + "(columns: courseCode,courseName,score). Returns the file path.")
    public String exportGradesCsv(
            @ToolParam(description = "The student's ID, for example S1001") String studentId,
            @ToolParam(description = "The student's course grades") List<GradeEntry> grades) {
        String id = requireId(studentId);
        requireGrades(grades);
        StringBuilder csv = new StringBuilder("courseCode,courseName,score\n");
        for (GradeEntry g : grades) {
            csv.append(csvField(g.courseCode())).append(',').append(csvField(g.courseName()))
                    .append(',').append(g.score()).append('\n');
        }
        return workspace.write(WorkspaceFiles.EXPORTS, id + "-grades.csv", csv.toString()).toString();
    }

    @Tool(name = "import_grades_csv", description = "Read a grades CSV file from the workspace imports folder "
            + "(columns: courseCode,courseName,score) and return its grades.")
    public List<GradeEntry> importGradesCsv(
            @ToolParam(description = "The CSV file name in the imports folder, for example S1001-grades.csv") String fileName) {
        List<String> lines = workspace.readLines(WorkspaceFiles.IMPORTS, fileName);
        List<GradeEntry> grades = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) { // line 0 is the header
            if (lines.get(i).isBlank()) {
                continue;
            }
            List<String> cells = parseCsvLine(lines.get(i));
            if (cells.size() != 3) {
                throw new IllegalArgumentException("Line " + (i + 1) + " must have 3 columns: " + lines.get(i));
            }
            int score;
            try {
                score = Integer.parseInt(cells.get(2).trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Line " + (i + 1) + ": score is not a number: " + cells.get(2));
            }
            GradeUtilityTools.requireValidScore(score);
            grades.add(new GradeEntry(cells.get(0).trim(), cells.get(1).trim(), score));
        }
        requireGrades(grades);
        return grades;
    }

    @Tool(name = "rank_students", description = "Rank students by average score (best first) and compute class statistics "
            + "(mean, median, standard deviation, min, max of the averages).")
    public Ranking rankStudents(
            @ToolParam(description = "The students with all their scores") List<StudentScores> students) {
        if (students == null || students.isEmpty()) {
            throw new IllegalArgumentException("At least one student is required");
        }
        record Avg(StudentScores student, double average) {
        }
        List<Avg> averages = students.stream()
                .peek(s -> requireScores(s.scores()))
                .map(s -> new Avg(s, average(s.scores())))
                .sorted(Comparator.comparingDouble(Avg::average).reversed())
                .toList();

        List<RankedStudent> ranking = new ArrayList<>();
        for (int i = 0; i < averages.size(); i++) {
            Avg current = averages.get(i);
            int rank = (i > 0 && current.average() == averages.get(i - 1).average())
                    ? ranking.get(i - 1).rank() : i + 1; // ties share the same rank
            ranking.add(new RankedStudent(rank, current.student().studentId(), current.student().name(),
                    current.average(), GradeUtilityTools.letterFor(current.average())));
        }
        List<Double> values = averages.stream().map(Avg::average).toList();
        return new Ranking(ranking, statistics(values));
    }

    @Tool(name = "list_generated_files", description = "List the report cards (reports), CSV exports (exports) "
            + "and importable CSV files (imports) present in the workspace.")
    public String listGeneratedFiles() {
        return List.of(WorkspaceFiles.REPORTS, WorkspaceFiles.EXPORTS, WorkspaceFiles.IMPORTS).stream()
                .map(folder -> folder + "/: " + workspace.list(folder))
                .collect(Collectors.joining("\n")) + "\nworkspace: " + workspace.root();
    }

    // ---------- helpers ----------

    static Statistics statistics(List<Double> values) {
        int n = values.size();
        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
        List<Double> sorted = values.stream().sorted().toList();
        double median = n % 2 == 1 ? sorted.get(n / 2) : (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2;
        double variance = values.stream().mapToDouble(v -> (v - mean) * (v - mean)).sum() / n;
        return new Statistics(n, GradeUtilityTools.round2(mean), GradeUtilityTools.round2(median),
                GradeUtilityTools.round2(Math.sqrt(variance)), sorted.get(0), sorted.get(n - 1));
    }

    static String mentionFor(double average) {
        if (average >= 90) return "Excellent";
        if (average >= 80) return "Very good";
        if (average >= 70) return "Good";
        if (average >= 60) return "Satisfactory";
        return "Insufficient";
    }

    private static double average(List<Integer> scores) {
        scores.forEach(GradeUtilityTools::requireValidScore);
        return GradeUtilityTools.round2(scores.stream().mapToInt(Integer::intValue).average().orElseThrow());
    }

    private static String requireId(String studentId) {
        if (studentId == null || studentId.isBlank()) {
            throw new IllegalArgumentException("Student ID must not be blank");
        }
        return studentId.trim().toUpperCase(Locale.ROOT);
    }

    private static void requireGrades(List<GradeEntry> grades) {
        if (grades == null || grades.isEmpty()) {
            throw new IllegalArgumentException("Grades must not be empty");
        }
        grades.forEach(g -> GradeUtilityTools.requireValidScore(g.score()));
    }

    private static void requireScores(List<Integer> scores) {
        if (scores == null || scores.isEmpty()) {
            throw new IllegalArgumentException("Every student needs at least one score");
        }
    }

    private static String csvField(String value) {
        String v = value == null ? "" : value;
        return v.contains(",") || v.contains("\"") ? '"' + v.replace("\"", "\"\"") + '"' : v;
    }

    static List<String> parseCsvLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    cell.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                cells.add(cell.toString());
                cell.setLength(0);
            } else {
                cell.append(c);
            }
        }
        cells.add(cell.toString());
        return cells;
    }
}
