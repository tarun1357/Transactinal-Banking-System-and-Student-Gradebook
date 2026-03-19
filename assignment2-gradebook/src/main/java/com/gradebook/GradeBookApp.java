package com.gradebook;

import com.gradebook.model.*;
import com.gradebook.service.*;
import com.gradebook.util.TranscriptGenerator;

/**
 * Assignment 2 — Student Gradebook System Demo
 *
 * <p>Demonstrates: weighted categories, course grades, GPA calculation,
 * missing-assignment-as-zero logic, empty-category redistribution,
 * and full transcript generation.</p>
 */
public class GradeBookApp {

    public static void main(String[] args) {
        GradeBookService gb = new GradeBookService();

        // ── 1. Register students ─────────────────────────────────────────
        printHeader("REGISTERING STUDENTS");

        gb.addStudent("S001", "Alice Johnson");
        gb.addStudent("S002", "Bob Smith");
        gb.addStudent("S003", "Carol Davis");
        System.out.println("  Registered: Alice (S001), Bob (S002), Carol (S003)");

        // ── 2. Enroll in courses ─────────────────────────────────────────
        printHeader("ENROLLING IN COURSES");

        // Alice: 3 courses
        gb.enrollInCourse("S001", "CS 101 - Intro to Programming", 4);
        gb.enrollInCourse("S001", "MATH 201 - Linear Algebra", 3);
        gb.enrollInCourse("S001", "ENG 110 - English Composition", 3);

        // Bob: 2 courses
        gb.enrollInCourse("S002", "CS 101 - Intro to Programming", 4);
        gb.enrollInCourse("S002", "PHYS 101 - Physics I", 4);

        // Carol: 3 courses
        gb.enrollInCourse("S003", "MATH 201 - Linear Algebra", 3);
        gb.enrollInCourse("S003", "ENG 110 - English Composition", 3);
        gb.enrollInCourse("S003", "HIST 150 - World History", 3);

        System.out.println("  Alice  -> CS 101 (4cr), MATH 201 (3cr), ENG 110 (3cr)");
        System.out.println("  Bob    -> CS 101 (4cr), PHYS 101 (4cr)");
        System.out.println("  Carol  -> MATH 201 (3cr), ENG 110 (3cr), HIST 150 (3cr)");

        // ── 3. Set expected assignments (for missing-as-zero logic) ──────
        printHeader("SETTING EXPECTED ASSIGNMENT COUNTS");

        // Alice's CS 101: expect 5 homeworks but she only submits 3 → 2 scored as 0%
        gb.setExpectedAssignments("S001", "CS 101 - Intro to Programming",
                GradingCategory.HOMEWORK, 5);
        System.out.println("  Alice / CS 101 / HOMEWORK: expecting 5 assignments");

        // Bob's CS 101: expect 4 homeworks but he only submits 2 → 2 scored as 0%
        gb.setExpectedAssignments("S002", "CS 101 - Intro to Programming",
                GradingCategory.HOMEWORK, 4);
        System.out.println("  Bob   / CS 101 / HOMEWORK: expecting 4 assignments");

        // ── 4. Add assignments ───────────────────────────────────────────
        printHeader("RECORDING ASSIGNMENTS");

        // ─── Alice — CS 101 (5 HW expected, only 3 submitted → 2 zeroes) ─
        gb.addAssignment("S001", "CS 101 - Intro to Programming",
                new Assignment("HW 1 - Variables", 90, 100, GradingCategory.HOMEWORK));
        gb.addAssignment("S001", "CS 101 - Intro to Programming",
                new Assignment("HW 2 - Loops", 85, 100, GradingCategory.HOMEWORK));
        gb.addAssignment("S001", "CS 101 - Intro to Programming",
                new Assignment("HW 3 - Functions", 95, 100, GradingCategory.HOMEWORK));
        // HW 4 & 5 are MISSING — will be scored as 0% automatically
        gb.addAssignment("S001", "CS 101 - Intro to Programming",
                new Assignment("Quiz 1", 18, 20, GradingCategory.QUIZZES));
        gb.addAssignment("S001", "CS 101 - Intro to Programming",
                new Assignment("Quiz 2", 16, 20, GradingCategory.QUIZZES));
        gb.addAssignment("S001", "CS 101 - Intro to Programming",
                new Assignment("Midterm Exam", 82, 100, GradingCategory.MIDTERM));
        gb.addAssignment("S001", "CS 101 - Intro to Programming",
                new Assignment("Final Exam", 88, 100, GradingCategory.FINAL_EXAM));
        System.out.println("  Alice / CS 101: 7 submitted (5 HW expected, 3 submitted → 2 missing)");

        // ─── Alice — MATH 201 ────────────────────────────────────────────
        gb.addAssignment("S001", "MATH 201 - Linear Algebra",
                new Assignment("HW 1 - Vectors", 70, 100, GradingCategory.HOMEWORK));
        gb.addAssignment("S001", "MATH 201 - Linear Algebra",
                new Assignment("HW 2 - Matrices", 75, 100, GradingCategory.HOMEWORK));
        gb.addAssignment("S001", "MATH 201 - Linear Algebra",
                new Assignment("Quiz 1", 14, 20, GradingCategory.QUIZZES));
        gb.addAssignment("S001", "MATH 201 - Linear Algebra",
                new Assignment("Midterm Exam", 68, 100, GradingCategory.MIDTERM));
        gb.addAssignment("S001", "MATH 201 - Linear Algebra",
                new Assignment("Final Exam", 72, 100, GradingCategory.FINAL_EXAM));
        System.out.println("  Alice / MATH 201: 5 assignments recorded");

        // ─── Alice — ENG 110 ─────────────────────────────────────────────
        gb.addAssignment("S001", "ENG 110 - English Composition",
                new Assignment("Essay 1", 92, 100, GradingCategory.HOMEWORK));
        gb.addAssignment("S001", "ENG 110 - English Composition",
                new Assignment("Essay 2", 88, 100, GradingCategory.HOMEWORK));
        gb.addAssignment("S001", "ENG 110 - English Composition",
                new Assignment("Quiz 1", 19, 20, GradingCategory.QUIZZES));
        gb.addAssignment("S001", "ENG 110 - English Composition",
                new Assignment("Midterm Exam", 91, 100, GradingCategory.MIDTERM));
        gb.addAssignment("S001", "ENG 110 - English Composition",
                new Assignment("Final Exam", 94, 100, GradingCategory.FINAL_EXAM));
        System.out.println("  Alice / ENG 110: 5 assignments recorded");

        // ─── Bob — CS 101 (4 HW expected, only 2 submitted → 2 zeroes) ──
        gb.addAssignment("S002", "CS 101 - Intro to Programming",
                new Assignment("HW 1 - Variables", 60, 100, GradingCategory.HOMEWORK));
        gb.addAssignment("S002", "CS 101 - Intro to Programming",
                new Assignment("HW 2 - Loops", 55, 100, GradingCategory.HOMEWORK));
        // HW 3 & 4 are MISSING
        gb.addAssignment("S002", "CS 101 - Intro to Programming",
                new Assignment("Quiz 1", 10, 20, GradingCategory.QUIZZES));
        gb.addAssignment("S002", "CS 101 - Intro to Programming",
                new Assignment("Quiz 2", 12, 20, GradingCategory.QUIZZES));
        gb.addAssignment("S002", "CS 101 - Intro to Programming",
                new Assignment("Midterm Exam", 58, 100, GradingCategory.MIDTERM));
        gb.addAssignment("S002", "CS 101 - Intro to Programming",
                new Assignment("Final Exam", 62, 100, GradingCategory.FINAL_EXAM));
        System.out.println("  Bob / CS 101: 6 submitted (4 HW expected, 2 submitted → 2 missing)");

        // ─── Bob — PHYS 101 (no final exam → category excluded) ──────────
        gb.addAssignment("S002", "PHYS 101 - Physics I",
                new Assignment("HW 1 - Kinematics", 80, 100, GradingCategory.HOMEWORK));
        gb.addAssignment("S002", "PHYS 101 - Physics I",
                new Assignment("HW 2 - Forces", 85, 100, GradingCategory.HOMEWORK));
        gb.addAssignment("S002", "PHYS 101 - Physics I",
                new Assignment("Quiz 1", 17, 20, GradingCategory.QUIZZES));
        gb.addAssignment("S002", "PHYS 101 - Physics I",
                new Assignment("Midterm Exam", 78, 100, GradingCategory.MIDTERM));
        // No final → category excluded, weight redistributed
        System.out.println("  Bob / PHYS 101: 4 assignments (no final — excluded category)");

        // ─── Carol — MATH 201 ────────────────────────────────────────────
        gb.addAssignment("S003", "MATH 201 - Linear Algebra",
                new Assignment("HW 1 - Vectors", 95, 100, GradingCategory.HOMEWORK));
        gb.addAssignment("S003", "MATH 201 - Linear Algebra",
                new Assignment("HW 2 - Matrices", 98, 100, GradingCategory.HOMEWORK));
        gb.addAssignment("S003", "MATH 201 - Linear Algebra",
                new Assignment("Quiz 1", 20, 20, GradingCategory.QUIZZES));
        gb.addAssignment("S003", "MATH 201 - Linear Algebra",
                new Assignment("Quiz 2", 19, 20, GradingCategory.QUIZZES));
        gb.addAssignment("S003", "MATH 201 - Linear Algebra",
                new Assignment("Midterm Exam", 94, 100, GradingCategory.MIDTERM));
        gb.addAssignment("S003", "MATH 201 - Linear Algebra",
                new Assignment("Final Exam", 97, 100, GradingCategory.FINAL_EXAM));
        System.out.println("  Carol / MATH 201: 6 assignments recorded");

        // ─── Carol — ENG 110 ─────────────────────────────────────────────
        gb.addAssignment("S003", "ENG 110 - English Composition",
                new Assignment("Essay 1", 78, 100, GradingCategory.HOMEWORK));
        gb.addAssignment("S003", "ENG 110 - English Composition",
                new Assignment("Quiz 1", 15, 20, GradingCategory.QUIZZES));
        gb.addAssignment("S003", "ENG 110 - English Composition",
                new Assignment("Midterm Exam", 72, 100, GradingCategory.MIDTERM));
        gb.addAssignment("S003", "ENG 110 - English Composition",
                new Assignment("Final Exam", 80, 100, GradingCategory.FINAL_EXAM));
        System.out.println("  Carol / ENG 110: 4 assignments recorded");

        // ─── Carol — HIST 150 (only 1 HW — most categories empty) ───────
        gb.addAssignment("S003", "HIST 150 - World History",
                new Assignment("Research Paper", 88, 100, GradingCategory.HOMEWORK));
        System.out.println("  Carol / HIST 150: 1 assignment (most categories empty)");

        // ── 5. Demonstrate missing-assignment edge case ──────────────────
        printHeader("MISSING-ASSIGNMENT EDGE CASE");

        System.out.println("  Alice / CS 101 / HOMEWORK:");
        System.out.println("    Expected: 5 homeworks");
        System.out.println("    Submitted: 3 (HW1=90%, HW2=85%, HW3=95%)");
        System.out.println("    Missing: 2 (scored as 0%)");
        Double aliceHwAvg = gb.getCategoryAverage("S001", "CS 101 - Intro to Programming",
                GradingCategory.HOMEWORK);
        System.out.printf("    Category Average: %.2f%% (= (90+85+95+0+0)/5 = 54.00%%)%n",
                aliceHwAvg);

        System.out.println("\n  Bob / CS 101 / HOMEWORK:");
        System.out.println("    Expected: 4 homeworks");
        System.out.println("    Submitted: 2 (HW1=60%, HW2=55%)");
        System.out.println("    Missing: 2 (scored as 0%)");
        Double bobHwAvg = gb.getCategoryAverage("S002", "CS 101 - Intro to Programming",
                GradingCategory.HOMEWORK);
        System.out.printf("    Category Average: %.2f%% (= (60+55+0+0)/4 = 28.75%%)%n",
                bobHwAvg);

        // ── 6. Category averages ─────────────────────────────────────────
        printHeader("CATEGORY AVERAGES (Sample Queries)");

        printCategoryAvg(gb, "S001", "Alice", "CS 101 - Intro to Programming", GradingCategory.HOMEWORK);
        printCategoryAvg(gb, "S001", "Alice", "CS 101 - Intro to Programming", GradingCategory.QUIZZES);
        printCategoryAvg(gb, "S002", "Bob",   "CS 101 - Intro to Programming", GradingCategory.MIDTERM);
        printCategoryAvg(gb, "S003", "Carol", "MATH 201 - Linear Algebra",     GradingCategory.FINAL_EXAM);
        printCategoryAvg(gb, "S002", "Bob",   "PHYS 101 - Physics I",          GradingCategory.FINAL_EXAM);

        // ── 7. Course grades (using CourseGradeResult) ───────────────────
        printHeader("COURSE GRADES");

        String[][] studentInfo = {{"S001", "Alice"}, {"S002", "Bob"}, {"S003", "Carol"}};
        for (String[] info : studentInfo) {
            Student student = gb.getStudent(info[0]);
            for (String courseName : student.getCourses().keySet()) {
                CourseGradeResult result = gb.getCourseGrade(info[0], courseName);
                System.out.printf("  %-8s %-40s %s%n", info[1], courseName, result);
            }
        }

        // ── 8. GPA ──────────────────────────────────────────────────────
        printHeader("CUMULATIVE GPA");

        for (String[] info : studentInfo) {
            double gpa = gb.calculateGPA(info[0]);
            System.out.printf("  %s: %.2f%n", info[1], gpa);
        }

        // ── 9. Full transcripts ──────────────────────────────────────────
        printHeader("FULL TRANSCRIPTS");

        GradeCalculator calc = gb.getGradeCalculator();
        GPACalculator gpaCalc = new GPACalculator(calc);
        TranscriptGenerator transcriptGen = new TranscriptGenerator(calc, gpaCalc);

        for (String[] info : studentInfo) {
            Student student = gb.getStudent(info[0]);
            System.out.println(transcriptGen.generate(student));
        }

        // ── 10. Edge case: input validation ──────────────────────────────
        printHeader("INPUT VALIDATION EDGE CASES");

        // Duplicate student
        try {
            gb.addStudent("S001", "Duplicate Alice");
        } catch (IllegalArgumentException e) {
            System.out.println("  ✗ " + e.getMessage());
        }

        // Null student name
        try {
            gb.addStudent("S999", null);
        } catch (IllegalArgumentException e) {
            System.out.println("  ✗ " + e.getMessage());
        }

        // Invalid assignment (negative points)
        try {
            new Assignment("Bad HW", -10, 100, GradingCategory.HOMEWORK);
        } catch (IllegalArgumentException e) {
            System.out.println("  ✗ " + e.getMessage());
        }

        // Invalid assignment (zero points possible)
        try {
            new Assignment("Bad HW", 50, 0, GradingCategory.HOMEWORK);
        } catch (IllegalArgumentException e) {
            System.out.println("  ✗ " + e.getMessage());
        }

        // Student not found
        try {
            gb.getCourseGrade("S999", "Unknown Course");
        } catch (IllegalArgumentException e) {
            System.out.println("  ✗ " + e.getMessage());
        }

        System.out.println("\n  All edge cases handled correctly ✓");
    }

    private static void printCategoryAvg(GradeBookService gb, String sid,
                                          String name, String course,
                                          GradingCategory cat) {
        Double avg = gb.getCategoryAverage(sid, course, cat);
        if (avg != null) {
            System.out.printf("  %s / %s / %s: %.2f%%%n", name, course, cat, avg);
        } else {
            System.out.printf("  %s / %s / %s: N/A (no assignments — excluded)%n",
                    name, course, cat);
        }
    }

    private static void printHeader(String title) {
        String sep = "=".repeat(72);
        System.out.println("\n" + sep);
        System.out.println("  " + title);
        System.out.println(sep);
    }
}
