package com.gradebook.service;

import com.gradebook.model.Assignment;
import com.gradebook.model.Course;
import com.gradebook.model.GradingCategory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Computes category averages, final weighted grades, and letter grades.
 *
 * <h3>SOLID Design</h3>
 * <ul>
 *   <li><b>SRP</b> — only handles grade math; no I/O, no student management.</li>
 *   <li><b>OCP</b> — grading scale is injected via {@link GradingScale}
 *       interface. New scales (plus/minus, pass/fail) can be added without
 *       modifying this class.</li>
 *   <li><b>DIP</b> — depends on the {@code GradingScale} abstraction, not
 *       on a concrete implementation.</li>
 * </ul>
 *
 * <h3>Missing-Assignment Handling</h3>
 * <p>When a course has defined expected assignment counts via
 * {@link Course#setExpectedAssignments}, any shortfall (submitted &lt;
 * expected) is treated as zero-scored assignments.  The category average
 * becomes:</p>
 * <pre>
 *   avg = (sum of submitted percentages + 0 × missing) / expected
 *       = sum of submitted percentages / expected
 * </pre>
 *
 * <h3>Empty-Category Redistribution</h3>
 * <p>Categories with <b>no assignments AND no expected count</b> are
 * excluded from the weighted calculation entirely.  Their weight is
 * redistributed proportionally among the remaining categories.</p>
 */
public class GradeCalculator {

    private final GradingScale gradingScale;

    /**
     * Creates a calculator with the standard US grading scale.
     */
    public GradeCalculator() {
        this(new StandardGradingScale());
    }

    /**
     * Creates a calculator with a custom grading scale (OCP).
     *
     * @param gradingScale the scale to use for letter-grade conversion
     */
    public GradeCalculator(GradingScale gradingScale) {
        if (gradingScale == null) {
            throw new IllegalArgumentException("GradingScale cannot be null.");
        }
        this.gradingScale = gradingScale;
    }

    // ── Category Average ─────────────────────────────────────────────────

    /**
     * Computes the average percentage for a specific category.
     *
     * <p>Handles three cases:</p>
     * <ol>
     *   <li><b>No expected count set, no submissions</b> → returns {@code null}
     *       (category will be excluded from weighted calc).</li>
     *   <li><b>Expected count set, some or no submissions</b> → average is
     *       computed over the expected count (shortfall scored as 0%).</li>
     *   <li><b>Normal case</b> → average of submitted assignments.</li>
     * </ol>
     *
     * @return the average percentage, or {@code null} if the category
     *         should be excluded
     */
    public Double getCategoryAverage(Course course, GradingCategory category) {
        List<Assignment> catAssignments = course.getAssignments().stream()
                .filter(a -> a.getCategory() == category)
                .collect(Collectors.toList());

        Integer expectedCount = course.getExpectedAssignmentCount(category);

        // Case 1: no expected count AND no submissions → exclude
        if (expectedCount == null && catAssignments.isEmpty()) {
            return null;
        }

        double sumPercentages = catAssignments.stream()
                .mapToDouble(Assignment::getPercentage)
                .sum();

        // Case 2: expected count is set → divide by expected (missing = 0)
        if (expectedCount != null && expectedCount > 0) {
            int divisor = Math.max(expectedCount, catAssignments.size());
            return sumPercentages / divisor;
        }

        // Case 3: normal — average of submitted assignments
        if (catAssignments.isEmpty()) {
            return 0.0;
        }
        return sumPercentages / catAssignments.size();
    }

    // ── Course Grade ─────────────────────────────────────────────────────

    /**
     * Computes the final weighted course grade.
     *
     * <p>Categories with no assignments (and no expected count) are
     * excluded and their weight is redistributed proportionally among
     * the remaining active categories.</p>
     *
     * @return a {@link CourseGradeResult} with percentage, letter, and GPA
     */
    public CourseGradeResult getCourseGrade(Course course) {
        Map<GradingCategory, Double> weights = course.getCategoryWeights();
        Map<GradingCategory, Double> activeWeights = new HashMap<>();
        Map<GradingCategory, Double> averages = new HashMap<>();

        for (Map.Entry<GradingCategory, Double> entry : weights.entrySet()) {
            Double avg = getCategoryAverage(course, entry.getKey());
            if (avg != null) {
                activeWeights.put(entry.getKey(), entry.getValue());
                averages.put(entry.getKey(), avg);
            }
        }

        if (activeWeights.isEmpty()) {
            return new CourseGradeResult(0.0, "F", 0.0);
        }

        // Redistribute weights proportionally among active categories
        double totalActiveWeight = activeWeights.values().stream()
                .mapToDouble(Double::doubleValue).sum();

        double finalPct = 0.0;
        for (Map.Entry<GradingCategory, Double> entry : activeWeights.entrySet()) {
            double normalizedWeight = entry.getValue() / totalActiveWeight;
            finalPct += averages.get(entry.getKey()) * normalizedWeight;
        }

        finalPct = Math.round(finalPct * 100.0) / 100.0;
        String letter = gradingScale.percentageToLetter(finalPct);
        double gpa = gradingScale.getGpaPoints(letter);

        return new CourseGradeResult(finalPct, letter, gpa);
    }

    // ── Delegations to GradingScale ──────────────────────────────────────

    /**
     * Converts a numeric percentage to a letter grade.
     */
    public String percentageToLetter(double pct) {
        return gradingScale.percentageToLetter(pct);
    }

    /**
     * Returns the GPA points for a letter grade.
     */
    public double getGpaPoints(String letter) {
        return gradingScale.getGpaPoints(letter);
    }
}
