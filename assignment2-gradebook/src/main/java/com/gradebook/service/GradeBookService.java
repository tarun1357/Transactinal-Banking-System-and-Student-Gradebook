package com.gradebook.service;

import com.gradebook.model.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * Orchestrator for the gradebook system.
 *
 * <p>Manages students, course enrollment, and assignment recording.
 * Delegates grade computation to {@link GradeCalculator} and GPA
 * computation to {@link GPACalculator}.</p>
 *
 * <h3>SOLID applied</h3>
 * <ul>
 *   <li><b>SRP</b> — orchestration only; math in calculators, formatting in generators.</li>
 *   <li><b>OCP</b> — grading scale is configurable via {@link GradingScale} injected
 *       into the calculator.</li>
 *   <li><b>DIP</b> — depends on calculator abstractions, not concrete math.</li>
 * </ul>
 */
public class GradeBookService {

    private static final Logger LOGGER = Logger.getLogger(GradeBookService.class.getName());

    private final Map<String, Student> students;
    private final GradeCalculator gradeCalculator;
    private final GPACalculator gpaCalculator;

    /**
     * Creates a GradeBookService with the standard grading scale.
     */
    public GradeBookService() {
        this(new GradeCalculator());
    }

    /**
     * Creates a GradeBookService with a custom GradeCalculator (e.g., one
     * configured with a different {@link GradingScale}).
     */
    public GradeBookService(GradeCalculator gradeCalculator) {
        this.students = new LinkedHashMap<>();
        this.gradeCalculator = gradeCalculator;
        this.gpaCalculator = new GPACalculator(gradeCalculator);
    }

    // ── Student management ────────────────────────────────────────────────

    /**
     * Registers a new student.
     *
     * @throws IllegalArgumentException if the student ID already exists
     *         or inputs are null/blank
     */
    public Student addStudent(String studentId, String name) {
        if (studentId == null || studentId.isBlank()) {
            throw new IllegalArgumentException("Student ID cannot be null or blank.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Student name cannot be null or blank.");
        }
        if (students.containsKey(studentId)) {
            String msg = "Student ID " + studentId + " already exists.";
            LOGGER.warning(msg);
            throw new IllegalArgumentException(msg);
        }
        Student student = new Student(studentId, name);
        students.put(studentId, student);
        LOGGER.info("Registered new student: " + name + " (" + studentId + ")");
        return student;
    }

    /**
     * Enrolls a student in a new course with default category weights.
     */
    public Course enrollInCourse(String studentId, String courseName, int creditHours) {
        Student student = getStudentOrThrow(studentId);
        Course course = new Course(courseName, creditHours);
        student.enroll(course);
        LOGGER.info("Enrolled student " + studentId + " in course " + courseName);
        return course;
    }

    // ── Assignments ───────────────────────────────────────────────────────

    /**
     * Records a graded assignment for a student in a specific course.
     *
     * @throws IllegalArgumentException if student/course not found or
     *         assignment is null
     */
    public void addAssignment(String studentId, String courseName, Assignment assignment) {
        if (assignment == null) {
            LOGGER.warning("Attempted to add a null assignment for student " + studentId);
            throw new IllegalArgumentException("Assignment cannot be null.");
        }
        Course course = getCourseOrThrow(studentId, courseName);
        course.addAssignment(assignment);
        LOGGER.info(String.format("Added assignment '%s' for student %s in %s", 
                assignment.getName(), studentId, courseName));
    }

    /**
     * Sets the expected number of assignments for a category in a course.
     * Missing assignments (submitted &lt; expected) will be scored as 0%.
     */
    public void setExpectedAssignments(String studentId, String courseName,
                                        GradingCategory category, int count) {
        Course course = getCourseOrThrow(studentId, courseName);
        course.setExpectedAssignments(category, count);
        LOGGER.info(String.format("Set expected %s assignments to %d for student %s in %s",
                category, count, studentId, courseName));
    }

    // ── Queries ───────────────────────────────────────────────────────────

    /**
     * Returns the average percentage for a category, or null if no
     * assignments exist (and no expected count is set).
     */
    public Double getCategoryAverage(String studentId, String courseName,
                                      GradingCategory category) {
        Course course = getCourseOrThrow(studentId, courseName);
        return gradeCalculator.getCategoryAverage(course, category);
    }

    /**
     * Returns the course grade result (percentage, letter, GPA points).
     */
    public CourseGradeResult getCourseGrade(String studentId, String courseName) {
        Course course = getCourseOrThrow(studentId, courseName);
        return gradeCalculator.getCourseGrade(course);
    }

    /**
     * Returns the letter grade for a course percentage.
     */
    public String getLetterGrade(double percentage) {
        return gradeCalculator.percentageToLetter(percentage);
    }

    /**
     * Calculates cumulative GPA weighted by credit hours.
     */
    public double calculateGPA(String studentId) {
        Student student = getStudentOrThrow(studentId);
        return gpaCalculator.calculateGPA(student);
    }

    // ── Accessors ─────────────────────────────────────────────────────────

    public Student getStudent(String studentId) {
        return students.get(studentId);
    }

    public Map<String, Student> getAllStudents() {
        return students;
    }

    public GradeCalculator getGradeCalculator() {
        return gradeCalculator;
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private Student getStudentOrThrow(String studentId) {
        Student student = students.get(studentId);
        if (student == null) {
            String msg = "Student " + studentId + " not found.";
            LOGGER.warning(msg);
            throw new IllegalArgumentException(msg);
        }
        return student;
    }

    private Course getCourseOrThrow(String studentId, String courseName) {
        Student student = getStudentOrThrow(studentId);
        Course course = student.getCourse(courseName);
        if (course == null) {
            String msg = String.format("Student %s is not enrolled in %s.", student.getName(), courseName);
            LOGGER.warning(msg);
            throw new IllegalArgumentException(msg);
        }
        return course;
    }
}
