package dev.ndione.mcptuto.service;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class StudentServiceTools {

    private static final Map<String, StudentProfile> STUDENTS = Map.of(
            "S1001", new StudentProfile("S1001", "Alice Martin", "Computer Science", 2),
            "S1002", new StudentProfile("S1002", "Malik Johnson", "Data Science", 1),
            "S1003", new StudentProfile("S1003", "Sofia Chen", "Mathematics", 3)
    );

    private static final Map<String, List<Grade>> GRADES = Map.of(
            "S1001", List.of(
                    new Grade("CS101", "Introduction to Programming", 92),
                    new Grade("MATH201", "Discrete Mathematics", 85),
                    new Grade("ENG101", "Academic Writing", 88)
            ),
            "S1002", List.of(
                    new Grade("DS101", "Data Science Fundamentals", 91),
                    new Grade("STAT110", "Introduction to Statistics", 87)
            ),
            "S1003", List.of(
                    new Grade("MATH301", "Linear Algebra", 94),
                    new Grade("MATH320", "Number Theory", 89)
            )
    );

    private static final Map<String, List<Course>> COURSES = Map.of(
            "S1001", List.of(
                    new Course("CS101", "Introduction to Programming", "Dr. Rivera", "Mon/Wed 10:00"),
                    new Course("MATH201", "Discrete Mathematics", "Prof. Okafor", "Tue/Thu 13:00")
            ),
            "S1002", List.of(
                    new Course("DS101", "Data Science Fundamentals", "Dr. Patel", "Mon/Wed 11:00"),
                    new Course("STAT110", "Introduction to Statistics", "Prof. Kim", "Tue/Thu 09:00")
            ),
            "S1003", List.of(
                    new Course("MATH301", "Linear Algebra", "Dr. Alvarez", "Mon/Wed 14:00"),
                    new Course("MATH320", "Number Theory", "Prof. Dubois", "Tue/Thu 10:00")
            )
    );

    @Tool(name = "get_student_profile", description = "Get a student's profile, including their name, program, and year of study.")
    public StudentProfile getStudentProfile(
            @ToolParam(description = "The student's ID, for example S1001") String studentId) {
        StudentProfile profile = STUDENTS.get(requireStudentId(studentId));
        if (profile == null) {
            throw new IllegalArgumentException("Unknown student ID: " + studentId);
        }
        return profile;
    }

    @Tool(name = "get_student_grades", description = "Get the list of course grades for a student.")
    public List<Grade> getGrades(
            @ToolParam(description = "The student's ID, for example S1001") String studentId) {
        String id = requireKnownStudent(studentId);
        return GRADES.get(id);
    }

    @Tool(name = "get_student_courses", description = "Get the courses a student is enrolled in, including instructors and schedules.")
    public List<Course> getCourses(
            @ToolParam(description = "The student's ID, for example S1001") String studentId) {
        String id = requireKnownStudent(studentId);
        return COURSES.get(id);
    }

    private String requireKnownStudent(String studentId) {
        String id = requireStudentId(studentId);
        if (!STUDENTS.containsKey(id)) {
            throw new IllegalArgumentException("Unknown student ID: " + studentId);
        }
        return id;
    }

    private String requireStudentId(String studentId) {
        if (studentId == null || studentId.isBlank()) {
            throw new IllegalArgumentException("Student ID must not be blank");
        }
        return studentId.trim().toUpperCase(Locale.ROOT);
    }

    public record StudentProfile(String studentId, String name, String program, int year) {
    }

    public record Grade(String courseCode, String courseName, int score) {
    }

    public record Course(String courseCode, String courseName, String instructor, String schedule) {
    }
}
