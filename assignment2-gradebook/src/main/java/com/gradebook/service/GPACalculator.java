package com.gradebook.service;

import com.gradebook.model.Course;
import com.gradebook.model.Student;

/**
 * Single-responsibility: calculates credit-hour-weighted cumulative GPA.
 *
 * <p>GPA = Σ(gradePoints × creditHours) / Σ(creditHours)</p>
 *
 * <p>Delegates per-course grade computation to {@link GradeCalculator},
 * which in turn uses the injected {@link GradingScale} for letter→GPA
 * mapping.</p>
 */
public class GPACalculator {

    private final GradeCalculator gradeCalculator;

    public GPACalculator(GradeCalculator gradeCalculator) {
        this.gradeCalculator = gradeCalculator;
    }

    /**
     * Computes the cumulative GPA for a student across all enrolled courses.
     *
     * @return GPA rounded to two decimal places, or 0.0 if not enrolled
     *         in any courses
     */
    public double calculateGPA(Student student) {
        if (student.getCourses().isEmpty()) {
            return 0.0;
        }

        double totalQualityPoints = 0.0;
        int totalCredits = 0;

        for (Course course : student.getCourses().values()) {
            CourseGradeResult result = gradeCalculator.getCourseGrade(course);
            totalQualityPoints += result.getGpaPoints() * course.getCreditHours();
            totalCredits += course.getCreditHours();
        }

        if (totalCredits == 0) {
            return 0.0;
        }

        return Math.round((totalQualityPoints / totalCredits) * 100.0) / 100.0;
    }
}
