package com.example.demo;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Har course ke access ke kitne mahine (0 ya record nahi = lifetime)
@Entity
@Table(name = "course_validity")
public class CourseValidity {

    @Id
    private Long courseId;

    private int months;

    public CourseValidity() {
    }

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public int getMonths() { return months; }
    public void setMonths(int months) { this.months = months; }
}