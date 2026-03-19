package com.gradebook.model;

import java.util.*;

/**
 * Represents a single course a student is enrolled in.
 *
 * <h3>Expected-Assignment Tracking</h3>
 * <p>A course can define how many assignments are expected per category via
 * {@link #setExpectedAssignments(GradingCategory, int)}.  When expected
 * counts are set, the {@code GradeCalculator} will treat any shortfall
 * as zeroes — i.e., if 5 homeworks are expected but only 3 are submitted,
 * the category average is computed over 5 assignments (2 scored as 0%).</p>
 *
 * <p>If no expected count is set for a category, the average is computed
 * only over the assignments that exist (the baseline behavior).</p>
 */
public class Course {

    /** Default category weights derived from {@link GradingCategory} enum. */
    private static final Map<GradingCategory, Double> DEFAULT_WEIGHTS;

    static {
        Map<GradingCategory, Double> w = new LinkedHashMap<>();
        for (GradingCategory cat : GradingCategory.values()) {
            w.put(cat, cat.getDefaultWeight());
        }
        DEFAULT_WEIGHTS = Collections.unmodifiableMap(w);
    }

    private final String courseName;
    private final int creditHours;
    private final Map<GradingCategory, Double> categoryWeights;
    private final List<Assignment> assignments;

    /**
     * Expected assignment counts per category.  If a category has an
     * expected count, missing assignments are scored as 0%.
     *
     * <p>Key = category, Value = expected number of assignments.</p>
     */
    private final Map<GradingCategory, Integer> expectedAssignments;

    // ── Constructors ─────────────────────────────────────────────────────

    /**
     * Creates a course with default category weights.
     */
    public Course(String courseName, int creditHours) {
        this(courseName, creditHours, null);
    }

    /**
     * Creates a course with custom category weights.
     *
     * @throws IllegalArgumentException if weights don't sum to 100 or
     *         creditHours is non-positive
     */
    public Course(String courseName, int creditHours,
                  Map<GradingCategory, Double> categoryWeights) {
        if (courseName == null || courseName.isBlank()) {
            throw new IllegalArgumentException("Course name cannot be null or blank.");
        }
        if (creditHours <= 0) {
            throw new IllegalArgumentException("Credit hours must be positive.");
        }

        this.courseName = courseName;
        this.creditHours = creditHours;
        this.categoryWeights = (categoryWeights != null)
                ? new LinkedHashMap<>(categoryWeights)
                : new LinkedHashMap<>(DEFAULT_WEIGHTS);
        this.assignments = new ArrayList<>();
        this.expectedAssignments = new EnumMap<>(GradingCategory.class);

        // Validate weights sum to 100
        double total = this.categoryWeights.values().stream()
                .mapToDouble(Double::doubleValue).sum();
        if (Math.abs(total - 100.0) > 0.01) {
            throw new IllegalArgumentException(
                    String.format("Category weights must total 100%%; got %.2f%%.", total));
        }
    }

    // ── Mutators ─────────────────────────────────────────────────────────

    /**
     * Adds a graded assignment to this course.
     *
     * @throws IllegalArgumentException if the assignment's category is not
     *         in this course's weight configuration
     */
    public void addAssignment(Assignment assignment) {
        if (!categoryWeights.containsKey(assignment.getCategory())) {
            throw new IllegalArgumentException(String.format(
                    "Category %s is not configured for course %s.",
                    assignment.getCategory(), courseName));
        }
        assignments.add(assignment);
    }

    /**
     * Sets the expected number of assignments for a category.
     *
     * <p>When set, the {@code GradeCalculator} treats any shortfall as
     * zero-scored assignments.  For example, if 5 homeworks are expected
     * but a student only submitted 3, the average is computed as:
     * {@code (sum of 3 submitted percentages + 0 + 0) / 5}.</p>
     *
     * @param category the grading category
     * @param count    the expected number of assignments (must be ≥ 0)
     */
    public void setExpectedAssignments(GradingCategory category, int count) {
        if (count < 0) {
            throw new IllegalArgumentException("Expected assignment count cannot be negative.");
        }
        expectedAssignments.put(category, count);
    }

    // ── Getters ──────────────────────────────────────────────────────────

    public String getCourseName()   { return courseName; }
    public int getCreditHours()     { return creditHours; }

    public Map<GradingCategory, Double> getCategoryWeights() {
        return Collections.unmodifiableMap(categoryWeights);
    }

    public List<Assignment> getAssignments() {
        return Collections.unmodifiableList(assignments);
    }

    /**
     * Returns the expected number of assignments for a category, or
     * {@code null} if no expectation is set (meaning only submitted
     * assignments count).
     */
    public Integer getExpectedAssignmentCount(GradingCategory category) {
        return expectedAssignments.get(category);
    }

    public Map<GradingCategory, Integer> getExpectedAssignments() {
        return Collections.unmodifiableMap(expectedAssignments);
    }

    @Override
    public String toString() {
        return String.format("Course{%s, %dcr, %d assignments}",
                courseName, creditHours, assignments.size());
    }
}
