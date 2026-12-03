package com.example.demo;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.entity.AppUser;
import com.example.demo.entity.Student;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

// Student ka apna profile: dekhna aur badalna
@RestController
@RequestMapping("/me")
public class ProfileController {

    @PersistenceContext
    private EntityManager em;

    private String emailOf(Jwt jwt) {
        return jwt.getSubject().trim().toLowerCase();
    }

    private ResponseEntity<Object> error(int status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }

    private AppUser findUser(String email) {
        List<AppUser> found = em.createQuery(
                "select u from AppUser u where lower(u.email) = :email",
                AppUser.class)
            .setParameter("email", email)
            .setMaxResults(1)
            .getResultList();
        return found.isEmpty() ? null : found.get(0);
    }

    private Student findStudent(String email) {
        List<Student> found = em.createQuery(
                "select s from Student s where lower(s.email) = :email "
                + "order by s.id", Student.class)
            .setParameter("email", email)
            .setMaxResults(1)
            .getResultList();
        return found.isEmpty() ? null : found.get(0);
    }

    private long count(String jpql, String email) {
        return em.createQuery(jpql, Long.class)
            .setParameter("email", email)
            .getSingleResult();
    }

    // Mera profile aur summary
    @GetMapping("/profile")
    @Transactional(readOnly = true)
    public ResponseEntity<Object> profile(@AuthenticationPrincipal Jwt jwt) {

        String email = emailOf(jwt);

        AppUser user = findUser(email);
        if (user == null) {
            return error(404, "Account not found");
        }

        Student student = findStudent(email);

        Long activeCourses = em.createQuery(
                "select count(distinct p.courseId) from Payment p "
                + "where lower(p.userEmail) = :email and p.status = 'PAID' "
                + "and (p.expiresAt is null or p.expiresAt > :now)",
                Long.class)
            .setParameter("email", email)
            .setParameter("now", Instant.now())
            .getSingleResult();

        Long spentPaise = em.createQuery(
                "select coalesce(sum(p.amountPaise), 0) from Payment p "
                + "where lower(p.userEmail) = :email and p.status = 'PAID'",
                Long.class)
            .setParameter("email", email)
            .getSingleResult();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("activeCourses", activeCourses);
        stats.put("lessonsCompleted", count(
            "select count(lp) from LessonProgress lp "
            + "where lower(lp.userEmail) = :email", email));
        stats.put("certificates", count(
            "select count(c) from CourseCertificate c "
            + "where lower(c.userEmail) = :email", email));
        stats.put("quizzesPassed", count(
            "select count(distinct a.courseId) from QuizAttempt a "
            + "where lower(a.userEmail) = :email and a.passed = true", email));
        stats.put("totalSpent", spentPaise / 100.0);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name", user.getName());
        result.put("email", user.getEmail());
        result.put("branch", student == null ? "" : student.getBranch());
        result.put("semester", student == null ? 1 : student.getSemester());
        result.put("stats", stats);
        return ResponseEntity.ok(result);
    }

    // Profile badlo (naam, branch, semester)
    @PutMapping("/profile")
    @Transactional
    public ResponseEntity<Object> update(
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal Jwt jwt) {

        String email = emailOf(jwt);

        String name = body.get("name") == null
                ? "" : String.valueOf(body.get("name")).trim();
        String branch = body.get("branch") == null
                ? "" : String.valueOf(body.get("branch")).trim();
        int semester = body.get("semester") instanceof Number number
                ? number.intValue() : 0;

        if (name.length() < 2 || name.length() > 100) {
            return error(400, "Name must be between 2 and 100 characters");
        }
        if (branch.isBlank() || branch.length() > 100) {
            return error(400, "Branch is required (max 100 characters)");
        }
        if (semester < 1 || semester > 12) {
            return error(400, "Semester must be between 1 and 12");
        }

        AppUser user = findUser(email);
        if (user == null) {
            return error(404, "Account not found");
        }

        user.setName(name);

        Student student = findStudent(email);
        if (student == null) {
            student = new Student();
            student.setEmail(email);
            student.setName(name);
            student.setBranch(branch);
            student.setSemester(semester);
            em.persist(student);
        } else {
            student.setName(name);
            student.setBranch(branch);
            student.setSemester(semester);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name", name);
        result.put("branch", branch);
        result.put("semester", semester);
        return ResponseEntity.ok(result);
    }
}