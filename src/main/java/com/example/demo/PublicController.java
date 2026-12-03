package com.example.demo;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

// Bina login ke: koi bhi certificate number se check kar sakta hai
// ki certificate asli hai ya nahi (sirf naam, course aur tareekh dikhti hai)
@RestController
@RequestMapping("/public")
public class PublicController {

    @PersistenceContext
    private EntityManager em;

    @GetMapping("/certificates/{certificateNo}")
    @Transactional(readOnly = true)
    public ResponseEntity<Object> verify(@PathVariable String certificateNo) {

        List<CourseCertificate> found = em.createQuery(
                "select c from CourseCertificate c "
                + "where upper(c.certificateNo) = :no",
                CourseCertificate.class)
            .setParameter("no", certificateNo.trim().toUpperCase())
            .getResultList();

        if (found.isEmpty()) {
            return ResponseEntity.status(404)
                .body(Map.of("message", "Certificate not found"));
        }

        CourseCertificate c = found.get(0);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("valid", true);
        result.put("certificateNo", c.getCertificateNo());
        result.put("studentName", c.getStudentName());
        result.put("courseTitle", c.getCourseTitle());
        result.put("issuedAt", c.getIssuedAt().toString());
        return ResponseEntity.ok(result);
    }
}