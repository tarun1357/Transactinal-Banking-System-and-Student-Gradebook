package com.gradebook.service;

/**
 * Immutable value object representing a computed course grade.
 *
 * <p>Replaces the raw {@code double[]} return type for cleaner,
 * self-documenting API usage.</p>
 */
public class CourseGradeResult {

    private final double percentage;
    private final String letterGrade;
    private final double gpaPoints;

    public CourseGradeResult(double percentage, String letterGrade, double gpaPoints) {
        this.percentage = percentage;
        this.letterGrade = letterGrade;
        this.gpaPoints = gpaPoints;
    }

    public double getPercentage()   { return percentage; }
    public String getLetterGrade()  { return letterGrade; }
    public double getGpaPoints()    { return gpaPoints; }

    @Override
    public String toString() {
        return String.format("%.2f%% (%s) — GPA: %.1f", percentage, letterGrade, gpaPoints);
    }
}
