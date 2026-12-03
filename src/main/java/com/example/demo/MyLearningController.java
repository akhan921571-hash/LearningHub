package com.example.demo;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

// Login kiye hue user ke apne courses (sirf wahi jinki validity baaki hai)
@RestController
@RequestMapping("/me")
public class MyLearningController {

    @PersistenceContext
    private EntityManager em;

    // Mere active (abhi valid) courses
    @GetMapping("/enrollments")
    @Transactional(readOnly = true)
    public List<Enrollment> myEnrollments(@AuthenticationPrincipal Jwt jwt) {
        String email = jwt.getSubject().trim().toLowerCase();

        return em.createQuery(
                "select e from Enrollment e "
                + "where lower(e.student.email) = :email "
                + "and exists (select p.id from Payment p "
                + "where lower(p.userEmail) = :email "
                + "and p.courseId = e.course.id and p.status = 'PAID' "
                + "and (p.expiresAt is null or p.expiresAt > :now)) "
                + "order by e.id",
                Enrollment.class)
            .setParameter("email", email)
            .setParameter("now", Instant.now())
            .getResultList();
    }

    // Meri saari purchases (valid aur expired dono)
    @GetMapping("/purchases")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> myPurchases(
            @AuthenticationPrincipal Jwt jwt) {

        String email = jwt.getSubject().trim().toLowerCase();
        Instant now = Instant.now();

        List<Payment> payments = em.createQuery(
                "select p from Payment p "
                + "where lower(p.userEmail) = :email and p.status = 'PAID' "
                + "order by p.id desc", Payment.class)
            .setParameter("email", email)
            .getResultList();

        List<Map<String, Object>> result = new ArrayList<>();

        for (Payment p : payments) {
            Instant paidAt = p.getPaidAt() != null
                ? p.getPaidAt() : p.getCreatedAt();

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("courseId", p.getCourseId());
            item.put("paidAt", paidAt == null ? null : paidAt.toString());
            item.put("expiresAt",
                p.getExpiresAt() == null ? null : p.getExpiresAt().toString());
            item.put("active",
                p.getExpiresAt() == null || p.getExpiresAt().isAfter(now));
            result.add(item);
        }
        return result;
    }
}