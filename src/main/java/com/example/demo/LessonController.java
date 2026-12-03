package com.example.demo;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

// Lessons: dekhna = login kiya hua user (enrolled ko link milta hai),
// add / edit / delete = sirf ADMIN (SecurityConfig ke /courses/** rule se)
@RestController
public class LessonController {

    @PersistenceContext
    private EntityManager em;

    private boolean isAdmin(Jwt jwt) {
        return "ADMIN".equals(jwt.getClaimAsString("role"));
    }

    private ResponseEntity<Object> bad(String message) {
        return ResponseEntity.badRequest().body(Map.of("message", message));
    }

    // Validation: title, type aur http/https link
    private String validate(Lesson lesson) {
        if (lesson.getTitle() == null || lesson.getTitle().isBlank()) {
            return "Lesson title is required";
        }
        String type = lesson.getType() == null
                ? "" : lesson.getType().trim().toUpperCase();
        if (!type.equals("VIDEO") && !type.equals("NOTES")) {
            return "Lesson type must be VIDEO or NOTES";
        }
        String url = lesson.getUrl() == null ? "" : lesson.getUrl().trim();
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return "Link must start with http:// or https://";
        }
        lesson.setTitle(lesson.getTitle().trim());
        lesson.setType(type);
        lesson.setUrl(url);
        return null;
    }

    // Course ke lessons
    @GetMapping("/courses/{courseId}/lessons")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(
            @PathVariable Long courseId,
            @AuthenticationPrincipal Jwt jwt) {

        boolean unlocked = isAdmin(jwt);

        if (!unlocked) {
            String email = jwt.getSubject().trim().toLowerCase();
            Long enrolled = em.createQuery(
                    "select count(p) from Payment p "
                    + "where lower(p.userEmail) = :email "
                    + "and p.courseId = :cid and p.status = 'PAID' "
                    + "and (p.expiresAt is null or p.expiresAt > :now)",
                    Long.class)
                .setParameter("email", email)
                .setParameter("cid", courseId)
                .setParameter("now", Instant.now())
                .getSingleResult();
            unlocked = enrolled > 0;
        }

        List<Lesson> lessons = em.createQuery(
                "select l from Lesson l where l.courseId = :cid "
                + "order by l.sortOrder, l.id", Lesson.class)
            .setParameter("cid", courseId)
            .getResultList();

        List<Map<String, Object>> result = new ArrayList<>();
        for (Lesson lesson : lessons) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", lesson.getId());
            item.put("title", lesson.getTitle());
            item.put("type", lesson.getType());
            item.put("sortOrder", lesson.getSortOrder());
            item.put("locked", !unlocked);
            // link sirf unlock hone par bheja jata hai
            item.put("url", unlocked ? lesson.getUrl() : null);
            result.add(item);
        }
        return result;
    }

    // Lesson add (ADMIN)
    @PostMapping("/courses/{courseId}/lessons")
    @Transactional
    public ResponseEntity<Object> add(
            @PathVariable Long courseId,
            @RequestBody Lesson lesson) {

        if (em.find(Course.class, courseId) == null) {
            return ResponseEntity.status(404)
                .body(Map.of("message", "Course not found"));
        }

        String error = validate(lesson);
        if (error != null) {
            return bad(error);
        }

        Integer max = em.createQuery(
                "select coalesce(max(l.sortOrder), 0) from Lesson l "
                + "where l.courseId = :cid", Integer.class)
            .setParameter("cid", courseId)
            .getSingleResult();

        lesson.setId(null);
        lesson.setCourseId(courseId);
        lesson.setSortOrder(max + 1);
        em.persist(lesson);

        return ResponseEntity.ok(lesson);
    }

    // Lesson edit (ADMIN)
    @PutMapping("/courses/{courseId}/lessons/{lessonId}")
    @Transactional
    public ResponseEntity<Object> update(
            @PathVariable Long courseId,
            @PathVariable Long lessonId,
            @RequestBody Lesson changes) {

        Lesson lesson = em.find(Lesson.class, lessonId);
        if (lesson == null || !lesson.getCourseId().equals(courseId)) {
            return ResponseEntity.status(404)
                .body(Map.of("message", "Lesson not found"));
        }

        String error = validate(changes);
        if (error != null) {
            return bad(error);
        }

        lesson.setTitle(changes.getTitle());
        lesson.setType(changes.getType());
        lesson.setUrl(changes.getUrl());
        return ResponseEntity.ok(lesson);
    }

    // Lesson delete (ADMIN)
    @DeleteMapping("/courses/{courseId}/lessons/{lessonId}")
    @Transactional
    public ResponseEntity<Object> delete(
            @PathVariable Long courseId,
            @PathVariable Long lessonId) {

        Lesson lesson = em.find(Lesson.class, lessonId);
        if (lesson == null || !lesson.getCourseId().equals(courseId)) {
            return ResponseEntity.status(404)
                .body(Map.of("message", "Lesson not found"));
        }

        em.remove(lesson);
        return ResponseEntity.ok(Map.of("message", "Lesson deleted"));
    }
}