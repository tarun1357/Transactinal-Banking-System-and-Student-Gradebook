package com.gradebook.model;

import java.util.*;

/**
 * Represents a student enrolled in one or more courses.
 *
 * <p>Identity is based on {@code studentId}.</p>
 */
public class Student {

    private final String studentId;
    private final String name;
    private final Map<String, Course> courses;  // courseName → Course

    /**
     * Creates a new student.
     *
     * @param studentId unique identifier (must not be null/blank)
     * @param name      display name (must not be null/blank)
     * @throws IllegalArgumentException if any parameter is invalid
     */
    public Student(String studentId, String name) {
        if (studentId == null || studentId.isBlank()) {
            throw new IllegalArgumentException("Student ID cannot be null or blank.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Student name cannot be null or blank.");
        }
        this.studentId = studentId;
        this.name = name;
        this.courses = new LinkedHashMap<>();
    }

    /**
     * Enroll this student in a course.
     *
     * @throws IllegalArgumentException if already enrolled in a course
     *         with the same name
     */
    public void enroll(Course course) {
        Objects.requireNonNull(course, "Course cannot be null.");
        if (courses.containsKey(course.getCourseName())) {
            throw new IllegalArgumentException(
                    String.format("Student %s is already enrolled in %s.",
                            name, course.getCourseName()));
        }
        courses.put(course.getCourseName(), course);
    }

    // ── Getters ──────────────────────────────────────────────────────────

    public String getStudentId() { return studentId; }
    public String getName()      { return name; }
    public Map<String, Course> getCourses() {
        return Collections.unmodifiableMap(courses);
    }

    /** Returns a specific course by name, or null if not enrolled. */
    public Course getCourse(String courseName) {
        return courses.get(courseName);
    }

    // ── Identity ─────────────────────────────────────────────────────────

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Student)) return false;
        return studentId.equals(((Student) o).studentId);
    }

    @Override
    public int hashCode() {
        return studentId.hashCode();
    }

    @Override
    public String toString() {
        return String.format("Student{%s, %s, %d courses}",
                studentId, name, courses.size());
    }
}
