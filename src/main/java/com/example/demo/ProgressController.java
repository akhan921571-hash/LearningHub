package com.example.demo;

import java.time.Instant;
import java.time.Year;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

// Student ki progress aur certificate
@RestController
@RequestMapping("/me")
public class ProgressController {

    // Certificate sirf poore course par: kam se kam itne lessons hone chahiye
    private static final int MIN_LESSONS_FOR_CERTIFICATE = 5;

    @PersistenceContext
    private EntityManager em;

    private String emailOf(Jwt jwt) {
        return jwt.getSubject().trim().toLowerCase();
    }

    private ResponseEntity<Object> error(int status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }

    // Kya is course ka access abhi chalu hai
    private boolean hasActiveAccess(String email, Long courseId) {
        Long count = em.createQuery(
                "select count(p) from Payment p "
                + "where lower(p.userEmail) = :email "
                + "and p.courseId = :cid and p.status = 'PAID' "
                + "and (p.expiresAt is null or p.expiresAt > :now)",
                Long.class)
            .setParameter("email", email)
            .setParameter("cid", courseId)
            .setParameter("now", Instant.now())
            .getSingleResult();
        return count > 0;
    }

    private long quizQuestionCount(Long courseId) {
        return em.createQuery(
                "select count(q) from QuizQuestion q where q.courseId = :cid",
                Long.class)
            .setParameter("cid", courseId)
            .getSingleResult();
    }

    private boolean quizPassed(String email, Long courseId) {
        Long count = em.createQuery(
                "select count(a) from QuizAttempt a "
                + "where lower(a.userEmail) = :email "
                + "and a.courseId = :cid and a.passed = true", Long.class)
            .setParameter("email", email)
            .setParameter("cid", courseId)
            .getSingleResult();
        return count > 0;
    }

    private long totalLessons(Long courseId) {
        return em.createQuery(
                "select count(l) from Lesson l where l.courseId = :cid",
                Long.class)
            .setParameter("cid", courseId)
            .getSingleResult();
    }

    // Complete kiye hue lessons (jo lessons delete ho gaye unhe ginte nahi)
    private List<Long> doneLessons(String email, Long courseId) {
        return em.createQuery(
                "select lp.lessonId from LessonProgress lp "
                + "where lower(lp.userEmail) = :email "
                + "and lp.courseId = :cid "
                + "and lp.lessonId in "
                + "(select l.id from Lesson l where l.courseId = :cid)",
                Long.class)
            .setParameter("email", email)
            .setParameter("cid", courseId)
            .getResultList();
    }

    // Mere active courses ki progress: courseId -> {total, completed, lessonIds}
    @GetMapping("/progress")
    @Transactional(readOnly = true)
    public Map<Long, Map<String, Object>> progress(
            @AuthenticationPrincipal Jwt jwt) {

        String email = emailOf(jwt);

        List<Long> courseIds = em.createQuery(
                "select distinct p.courseId from Payment p "
                + "where lower(p.userEmail) = :email "
                + "and p.status = 'PAID' "
                + "and (p.expiresAt is null or p.expiresAt > :now)",
                Long.class)
            .setParameter("email", email)
            .setParameter("now", Instant.now())
            .getResultList();

        Map<Long, Map<String, Object>> result = new LinkedHashMap<>();

        for (Long courseId : courseIds) {
            List<Long> done = doneLessons(email, courseId);

            Map<String, Object> item = new LinkedHashMap<>();
            long total = totalLessons(courseId);

            item.put("total", total);
            item.put("completed", done.size());
            item.put("lessonIds", done);
            item.put("minLessons", MIN_LESSONS_FOR_CERTIFICATE);
            long questions = quizQuestionCount(courseId);
            boolean quizOk = questions == 0 || quizPassed(email, courseId);

            item.put("quizQuestions", questions);
            item.put("quizPassed", quizOk);
            item.put("certificateReady",
                total >= MIN_LESSONS_FOR_CERTIFICATE
                    && done.size() >= total
                    && quizOk);
            result.put(courseId, item);
        }
        return result;
    }

    // Lesson complete mark karo
    @PostMapping("/progress/{courseId}/lessons/{lessonId}")
    @Transactional
    public ResponseEntity<Object> complete(
            @PathVariable Long courseId,
            @PathVariable Long lessonId,
            @AuthenticationPrincipal Jwt jwt) {

        String email = emailOf(jwt);

        if (!hasActiveAccess(email, courseId)) {
            return error(403, "Your access to this course is not active");
        }

        Lesson lesson = em.find(Lesson.class, lessonId);
        if (lesson == null || !courseId.equals(lesson.getCourseId())) {
            return error(404, "Lesson not found");
        }

        Long exists = em.createQuery(
                "select count(lp) from LessonProgress lp "
                + "where lower(lp.userEmail) = :email "
                + "and lp.lessonId = :lid", Long.class)
            .setParameter("email", email)
            .setParameter("lid", lessonId)
            .getSingleResult();

        if (exists == 0) {
            LessonProgress progress = new LessonProgress();
            progress.setUserEmail(email);
            progress.setCourseId(courseId);
            progress.setLessonId(lessonId);
            em.persist(progress);
        }

        return ResponseEntity.ok(Map.of("message", "Lesson marked as complete"));
    }

    // Lesson complete ka nishan hatao
    @DeleteMapping("/progress/{courseId}/lessons/{lessonId}")
    @Transactional
    public ResponseEntity<Object> undo(
            @PathVariable Long courseId,
            @PathVariable Long lessonId,
            @AuthenticationPrincipal Jwt jwt) {

        em.createQuery(
                "delete from LessonProgress lp "
                + "where lower(lp.userEmail) = :email "
                + "and lp.lessonId = :lid and lp.courseId = :cid")
            .setParameter("email", emailOf(jwt))
            .setParameter("lid", lessonId)
            .setParameter("cid", courseId)
            .executeUpdate();

        return ResponseEntity.ok(Map.of("message", "Progress updated"));
    }

    private Map<String, Object> toMap(CourseCertificate c) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("certificateNo", c.getCertificateNo());
        item.put("courseId", c.getCourseId());
        item.put("courseTitle", c.getCourseTitle());
        item.put("studentName", c.getStudentName());
        item.put("issuedAt", c.getIssuedAt().toString());
        item.put("instructorName", c.getInstructorName());
        item.put("lessonsCompleted", c.getLessonsCompleted());
        return item;
    }

    // Mere saare certificates
    @GetMapping("/certificates")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> certificates(
            @AuthenticationPrincipal Jwt jwt) {

        List<CourseCertificate> found = em.createQuery(
                "select c from CourseCertificate c "
                + "where lower(c.userEmail) = :email order by c.id desc",
                CourseCertificate.class)
            .setParameter("email", emailOf(jwt))
            .getResultList();

        List<Map<String, Object>> result = new ArrayList<>();
        for (CourseCertificate c : found) {
            result.add(toMap(c));
        }
        return result;
    }

    // Certificate lo (sirf tab jab saare lessons complete hon)
    @PostMapping("/certificates/{courseId}")
    @Transactional
    public ResponseEntity<Object> issue(
            @PathVariable Long courseId,
            @AuthenticationPrincipal Jwt jwt) {

        String email = emailOf(jwt);

        List<CourseCertificate> existing = em.createQuery(
                "select c from CourseCertificate c "
                + "where lower(c.userEmail) = :email and c.courseId = :cid",
                CourseCertificate.class)
            .setParameter("email", email)
            .setParameter("cid", courseId)
            .getResultList();

        if (!existing.isEmpty()) {
            return ResponseEntity.ok(toMap(existing.get(0)));
        }

        long total = totalLessons(courseId);

        if (total < MIN_LESSONS_FOR_CERTIFICATE) {
            return error(400, "Certificates are issued for courses with at least "
                + MIN_LESSONS_FOR_CERTIFICATE + " lessons");
        }

        if (doneLessons(email, courseId).size() < total) {
            return error(400, "Complete all lessons to get your certificate");
        }

        if (quizQuestionCount(courseId) > 0 && !quizPassed(email, courseId)) {
            return error(400, "Pass the course quiz to get your certificate");
        }
        List<Object[]> courseRows = em.createQuery(
                "select c.title, c.instructor from Course c where c.id = :id",
                Object[].class)
            .setParameter("id", courseId)
            .getResultList();

        if (courseRows.isEmpty()) {
            return error(404, "Course not found");
        }

        List<String> dbNames = em.createQuery(
                "select u.name from AppUser u where lower(u.email) = :email",
                String.class)
            .setParameter("email", email)
            .getResultList();

        String name = dbNames.isEmpty()
            ? jwt.getClaimAsString("name") : dbNames.get(0);

        CourseCertificate certificate = new CourseCertificate();
        certificate.setCertificateNo(
            "LH-" + Year.now() + "-"
            + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        certificate.setUserEmail(email);
        certificate.setStudentName(name == null || name.isBlank() ? email : name);
        certificate.setCourseId(courseId);
        certificate.setCourseTitle(String.valueOf(courseRows.get(0)[0]));
        certificate.setInstructorName(
            courseRows.get(0)[1] == null
                ? null : String.valueOf(courseRows.get(0)[1]));
        certificate.setLessonsCompleted((int) total);
        em.persist(certificate);

        return ResponseEntity.ok(toMap(certificate));
    }
}