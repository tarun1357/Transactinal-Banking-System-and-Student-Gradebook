package com.gradebook.model;

/**
 * Enum representing the standard grading categories.
 *
 * <p>Each constant carries a human-readable display name used in
 * transcripts and reports, and a default weight for the category.</p>
 *
 * <p>Default weights per the specification:</p>
 * <ul>
 *   <li>Homework — 20%</li>
 *   <li>Quizzes — 20%</li>
 *   <li>Midterm — 25%</li>
 *   <li>Final Exam — 35%</li>
 * </ul>
 */
public enum GradingCategory {

    HOMEWORK("Homework", 20.0),
    QUIZZES("Quizzes", 20.0),
    MIDTERM("Midterm", 25.0),
    FINAL_EXAM("Final Exam", 35.0);

    private final String displayName;
    private final double defaultWeight;

    GradingCategory(String displayName, double defaultWeight) {
        this.displayName = displayName;
        this.defaultWeight = defaultWeight;
    }

    /** Human-readable name for transcripts and reports. */
    public String getDisplayName() { return displayName; }

    /** Default weight for this category (out of 100). */
    public double getDefaultWeight() { return defaultWeight; }

    @Override
    public String toString() {
        return displayName;
    }
}
