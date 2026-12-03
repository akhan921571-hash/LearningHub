
package com.example.demo;

import java.util.List;

import org.springframework.stereotype.Service;

import com.example.demo.entity.Student;
import com.example.demo.repository.StudentRepository;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;

    public EnrollmentService(
            EnrollmentRepository enrollmentRepository,
            StudentRepository studentRepository,
            CourseRepository courseRepository) {

        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
    }

    // Add Enrollment
    public Enrollment addEnrollment(Enrollment enrollment) {

        Student student = studentRepository
                .findById(enrollment.getStudent().getId())
                .orElseThrow(() ->
                        new RuntimeException("Student not found"));

        Course course = courseRepository
                .findById(enrollment.getCourse().getId())
                .orElseThrow(() ->
                        new RuntimeException("Course not found"));

        enrollment.setStudent(student);
        enrollment.setCourse(course);

        return enrollmentRepository.save(enrollment);
    }

    // Get All Enrollments
    public List<Enrollment> getAllEnrollments() {
        return enrollmentRepository.findAll();
    }

    // Get Enrollment By ID
    public Enrollment getEnrollmentById(Long id) {
        return enrollmentRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Enrollment not found"));
    }

    // Update Enrollment
    public Enrollment updateEnrollment(Long id, Enrollment details) {

        Enrollment existing = enrollmentRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Enrollment not found"));

        Student student = studentRepository
                .findById(details.getStudent().getId())
                .orElseThrow(() ->
                        new RuntimeException("Student not found"));

        Course course = courseRepository
                .findById(details.getCourse().getId())
                .orElseThrow(() ->
                        new RuntimeException("Course not found"));

        existing.setStudent(student);
        existing.setCourse(course);

        return enrollmentRepository.save(existing);
    }

    // Delete Enrollment
    public void deleteEnrollment(Long id) {

        Enrollment existing = enrollmentRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Enrollment not found"));

        enrollmentRepository.delete(existing);
    }
}
