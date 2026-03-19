package com.gradebook.service;

/**
 * Strategy interface for grading scales (Open/Closed Principle).
 *
 * <p>Allows the grade calculation engine to support different grading
 * systems without modification — just inject a different implementation.</p>
 *
 * <h3>Default implementation: {@link StandardGradingScale}</h3>
 * <p>A (90-100), B (80-89), C (70-79), D (60-69), F (below 60)</p>
 *
 * <h3>Extensibility examples</h3>
 * <ul>
 *   <li>Plus/minus scale (A+, A, A−, B+, ...)</li>
 *   <li>Pass/Fail scale</li>
 *   <li>International grading systems</li>
 * </ul>
 */
public interface GradingScale {

    /**
     * Converts a numeric percentage (0–100) to a letter grade.
     */
    String percentageToLetter(double percentage);

    /**
     * Returns the GPA quality points for the given letter grade.
     */
    double getGpaPoints(String letterGrade);
}
