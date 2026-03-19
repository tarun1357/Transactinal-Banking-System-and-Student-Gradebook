package com.gradebook.util;

import com.gradebook.model.*;
import com.gradebook.service.CourseGradeResult;
import com.gradebook.service.GradeCalculator;
import com.gradebook.service.GPACalculator;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Single-responsibility: formats academic transcripts as plain text.
 */
public class TranscriptGenerator {

    private final GradeCalculator gradeCalculator;
    private final GPACalculator gpaCalculator;

    public TranscriptGenerator(GradeCalculator gradeCalculator,
                                GPACalculator gpaCalculator) {
        this.gradeCalculator = gradeCalculator;
        this.gpaCalculator = gpaCalculator;
    }

    /**
     * Generates a formatted academic transcript for the given student.
     */
    public String generate(Student student) {
        double gpa = gpaCalculator.calculateGPA(student);
        StringBuilder sb = new StringBuilder();
        String sep = "=".repeat(72);
        String line = "-".repeat(72);

        sb.append(sep).append("\n");
        sb.append("  ACADEMIC TRANSCRIPT\n");
        sb.append(sep).append("\n");
        sb.append(String.format("  Student ID : %s%n", student.getStudentId()));
        sb.append(String.format("  Name       : %s%n", student.getName()));
        sb.append(String.format("  Courses    : %d%n", student.getCourses().size()));
        sb.append(sep).append("\n");

        for (Course course : student.getCourses().values()) {
            CourseGradeResult result = gradeCalculator.getCourseGrade(course);

            sb.append(String.format("%n  ┌─ %s (%d credits)%n",
                    course.getCourseName(), course.getCreditHours()));
            sb.append("  │\n");

            // Category breakdown
            for (GradingCategory cat : GradingCategory.values()) {
                Double avg = gradeCalculator.getCategoryAverage(course, cat);
                double weight = course.getCategoryWeights().getOrDefault(cat, 0.0);
                Integer expected = course.getExpectedAssignmentCount(cat);

                List<Assignment> catAssignments = course.getAssignments().stream()
                        .filter(a -> a.getCategory() == cat)
                        .collect(Collectors.toList());

                if (avg != null) {
                    String countInfo = catAssignments.size() + " submitted";
                    if (expected != null) {
                        int missing = Math.max(0, expected - catAssignments.size());
                        countInfo += String.format(", %d expected", expected);
                        if (missing > 0) {
                            countInfo += String.format(", %d missing (scored as 0)", missing);
                        }
                    }
                    sb.append(String.format("  │  %-12s (weight %2.0f%%): %6.2f%%  [%s]%n",
                            cat, weight, avg, countInfo));
                    for (Assignment a : catAssignments) {
                        sb.append(String.format("  │    • %s: %.1f/%.1f (%.1f%%)%n",
                                a.getName(), a.getPointsEarned(),
                                a.getPointsPossible(), a.getPercentage()));
                    }
                } else {
                    sb.append(String.format("  │  %-12s (weight %2.0f%%):   N/A   [no assignments — excluded]%n",
                            cat, weight));
                }
            }

            sb.append("  │\n");
            sb.append(String.format("  │  Final Grade: %s%n", result));
            sb.append("  └").append("─".repeat(50)).append("\n");
        }

        sb.append("\n").append(line).append("\n");
        sb.append(String.format("  Cumulative GPA: %.2f%n", gpa));
        sb.append(sep).append("\n");

        return sb.toString();
    }
}
