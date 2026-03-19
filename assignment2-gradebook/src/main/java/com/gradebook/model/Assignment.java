package com.gradebook.model;

import java.util.Objects;

/**
 * Immutable value object representing a single graded assignment.
 *
 * <p>Once created, its fields cannot change.  The percentage is
 * computed on-the-fly via {@link #getPercentage()}.</p>
 *
 * <p>Equality is based on {@code name} + {@code category}.</p>
 */
public class Assignment {

    private final String name;
    private final double pointsEarned;
    private final double pointsPossible;
    private final GradingCategory category;

    /**
     * Creates a new graded assignment.
     *
     * @param name           human-readable name (e.g. "HW 3 — Recursion")
     * @param pointsEarned   points the student received (≥ 0)
     * @param pointsPossible maximum possible points (&gt; 0)
     * @param category       the grading category this assignment belongs to
     * @throws IllegalArgumentException if any parameter is invalid
     */
    public Assignment(String name, double pointsEarned, double pointsPossible,
                      GradingCategory category) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Assignment name cannot be null or blank.");
        }
        Objects.requireNonNull(category, "GradingCategory cannot be null.");
        if (pointsPossible <= 0) {
            throw new IllegalArgumentException("pointsPossible must be positive.");
        }
        if (pointsEarned < 0) {
            throw new IllegalArgumentException("pointsEarned cannot be negative.");
        }

        this.name = name;
        this.pointsEarned = pointsEarned;
        this.pointsPossible = pointsPossible;
        this.category = category;
    }

    // ── Getters ──────────────────────────────────────────────────────────

    public String getName()               { return name; }
    public double getPointsEarned()       { return pointsEarned; }
    public double getPointsPossible()     { return pointsPossible; }
    public GradingCategory getCategory()  { return category; }

    /**
     * Returns the score as a percentage (0–100+).
     * <p>Safe: {@code pointsPossible > 0} is guaranteed by the constructor.</p>
     */
    public double getPercentage() {
        return (pointsEarned / pointsPossible) * 100.0;
    }

    // ── Identity (value object — name + category) ────────────────────────

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Assignment)) return false;
        Assignment that = (Assignment) o;
        return name.equals(that.name) && category == that.category;
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, category);
    }

    @Override
    public String toString() {
        return String.format("Assignment{%s, %.1f/%.1f, %s}",
                name, pointsEarned, pointsPossible, category);
    }
}
