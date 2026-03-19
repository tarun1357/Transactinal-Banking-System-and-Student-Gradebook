package com.gradebook.service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Standard US letter-grade scale.
 *
 * <pre>
 *   A  →  90–100  →  4.0
 *   B  →  80–89   →  3.0
 *   C  →  70–79   →  2.0
 *   D  →  60–69   →  1.0
 *   F  →   0–59   →  0.0
 * </pre>
 *
 * <p>Implements {@link GradingScale} so it can be swapped for other
 * scales without touching the calculator logic (OCP).</p>
 */
public class StandardGradingScale implements GradingScale {

    /**
     * Thresholds in descending order: [lowerBound, letterChar].
     */
    private static final int[][] LETTER_THRESHOLDS = {
            {90, 'A'}, {80, 'B'}, {70, 'C'}, {60, 'D'}, {0, 'F'}
    };

    private static final Map<String, Double> GPA_POINTS;

    static {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("A", 4.0);
        m.put("B", 3.0);
        m.put("C", 2.0);
        m.put("D", 1.0);
        m.put("F", 0.0);
        GPA_POINTS = Collections.unmodifiableMap(m);
    }

    @Override
    public String percentageToLetter(double percentage) {
        for (int[] entry : LETTER_THRESHOLDS) {
            if (percentage >= entry[0]) {
                return String.valueOf((char) entry[1]);
            }
        }
        return "F";
    }

    @Override
    public double getGpaPoints(String letterGrade) {
        return GPA_POINTS.getOrDefault(letterGrade, 0.0);
    }
}
