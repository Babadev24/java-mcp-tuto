package dev.ndione.mcpstdio.service;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Stateless grade helpers exposed over MCP stdio. They complement the student tools of the
 * SSE server: the LLM fetches grades there, then computes averages / letters here.
 */
@Component
public class GradeUtilityTools {

    @Tool(name = "calculate_average", description = "Calculate the average of a list of scores between 0 and 100, rounded to 2 decimals.")
    public double calculateAverage(
            @ToolParam(description = "The scores, for example [92, 85, 88]") List<Integer> scores) {
        if (scores == null || scores.isEmpty()) {
            throw new IllegalArgumentException("Scores must not be empty");
        }
        scores.forEach(GradeUtilityTools::requireValidScore);
        return round2(scores.stream().mapToInt(Integer::intValue).average().orElseThrow());
    }

    @Tool(name = "score_to_letter_grade", description = "Convert a score between 0 and 100 to a letter grade (A, B, C, D or F).")
    public String scoreToLetterGrade(
            @ToolParam(description = "The score, between 0 and 100") int score) {
        return letterFor(score);
    }

    static String letterFor(double score) {
        requireValidScore(score);
        if (score >= 90) return "A";
        if (score >= 80) return "B";
        if (score >= 70) return "C";
        if (score >= 60) return "D";
        return "F";
    }

    static void requireValidScore(double score) {
        if (score < 0 || score > 100) {
            throw new IllegalArgumentException("Score must be between 0 and 100: " + score);
        }
    }

    static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
