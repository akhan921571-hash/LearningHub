package com.example.demo;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

// Course ki validity: dekhna = sab login user, badalna = sirf ADMIN
@RestController
public class CourseValidityController {

    @PersistenceContext
    private EntityManager em;

    // courseId -> mahine
    @GetMapping("/courses/validity")
    @Transactional(readOnly = true)
    public Map<Long, Integer> all() {
        Map<Long, Integer> result = new LinkedHashMap<>();

        for (CourseValidity v : em.createQuery(
                "select v from CourseValidity v", CourseValidity.class)
                .getResultList()) {
            result.put(v.getCourseId(), v.getMonths());
        }
        return result;
    }

    // ADMIN: validity set karo (0 = lifetime)
    @PutMapping("/courses/{courseId}/validity")
    @Transactional
    public ResponseEntity<Object> set(
            @PathVariable Long courseId,
            @RequestBody Map<String, Integer> body) {

        Integer months = body.get("months");

        if (months == null || months < 0 || months > 120) {
            return ResponseEntity.badRequest().body(Map.of(
                "message", "Months must be between 0 and 120 (0 = lifetime)"));
        }

        if (em.find(Course.class, courseId) == null) {
            return ResponseEntity.status(404)
                .body(Map.of("message", "Course not found"));
        }

        CourseValidity validity = em.find(CourseValidity.class, courseId);

        if (validity == null) {
            validity = new CourseValidity();
            validity.setCourseId(courseId);
            validity.setMonths(months);
            em.persist(validity);
        } else {
            validity.setMonths(months);
        }

        return ResponseEntity.ok(Map.of("message", "Validity saved"));
    }
}