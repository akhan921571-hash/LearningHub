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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

// Quiz: sawal banana = ADMIN (/admin/**), quiz dena = student (/me/**)
@RestController
public class QuizController {

    // Pass hone ke liye kitne percent chahiye
    private static final int PASS_PERCENT = 60;

    @PersistenceContext
    private EntityManager em;

    private String emailOf(Jwt jwt) {
        return jwt.getSubject().trim().toLowerCase();
    }

    private ResponseEntity<Object> error(int status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private List<QuizQuestion> questionsOf(Long courseId) {
        return em.createQuery(
                "select q from QuizQuestion q where q.courseId = :cid "
                + "order by q.sortOrder, q.id", QuizQuestion.class)
            .setParameter("cid", courseId)
            .getResultList();
    }

    private List<String> optionsOf(QuizQuestion q) {
        return List.of(
            q.getOptionA(), q.getOptionB(), q.getOptionC(), q.getOptionD());
    }

    // Kya student ka is course pe abhi access chalu hai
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

    // ---------------- ADMIN ----------------

    // Course ke saare sawal (sahi jawab ke saath)
    @GetMapping("/admin/courses/{courseId}/quiz")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> adminQuiz(@PathVariable Long courseId) {
        List<Map<String, Object>> result = new ArrayList<>();

        for (QuizQuestion q : questionsOf(courseId)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", q.getId());
            item.put("question", q.getQuestionText());
            item.put("options", optionsOf(q));
            item.put("correctIndex", q.getCorrectIndex());
            result.add(item);
        }
        return result;
    }

    // Naya sawal jodo
    @PostMapping("/admin/courses/{courseId}/quiz/questions")
    @Transactional
    public ResponseEntity<Object> addQuestion(
            @PathVariable Long courseId,
            @RequestBody Map<String, Object> body) {

        if (em.find(Course.class, courseId) == null) {
            return error(404, "Course not found");
        }

        String question = text(body.get("question"));
        if (question.isBlank() || question.length() > 500) {
            return error(400, "Question is required (max 500 characters)");
        }

        Object rawOptions = body.get("options");
        if (!(rawOptions instanceof List<?> list) || list.size() != 4) {
            return error(400, "Exactly 4 options are required");
        }

        List<String> options = new ArrayList<>();
        for (Object option : list) {
            String value = text(option);
            if (value.isBlank() || value.length() > 300) {
                return error(400,
                    "Every option is required (max 300 characters)");
            }
            options.add(value);
        }

        int correct = body.get("correctIndex") instanceof Number number
                ? number.intValue() : -1;
        if (correct < 0 || correct > 3) {
            return error(400, "Choose the correct answer");
        }

        Integer max = em.createQuery(
                "select coalesce(max(q.sortOrder), 0) from QuizQuestion q "
                + "where q.courseId = :cid", Integer.class)
            .setParameter("cid", courseId)
            .getSingleResult();

        QuizQuestion q = new QuizQuestion();
        q.setCourseId(courseId);
        q.setQuestionText(question);
        q.setOptionA(options.get(0));
        q.setOptionB(options.get(1));
        q.setOptionC(options.get(2));
        q.setOptionD(options.get(3));
        q.setCorrectIndex(correct);
        q.setSortOrder(max + 1);
        em.persist(q);

        return ResponseEntity.ok(Map.of("message", "Question added"));
    }

    // Sawal hatao
    @DeleteMapping("/admin/quiz/questions/{questionId}")
    @Transactional
    public ResponseEntity<Object> deleteQuestion(
            @PathVariable Long questionId) {

        QuizQuestion q = em.find(QuizQuestion.class, questionId);
        if (q == null) {
            return error(404, "Question not found");
        }

        em.remove(q);
        return ResponseEntity.ok(Map.of("message", "Question deleted"));
    }

    // ---------------- STUDENT ----------------

    // Quiz ke sawal (sahi jawab nahi bheje jaate)
    @GetMapping("/me/courses/{courseId}/quiz")
    @Transactional(readOnly = true)
    public ResponseEntity<Object> quiz(
            @PathVariable Long courseId,
            @AuthenticationPrincipal Jwt jwt) {

        if (!hasActiveAccess(emailOf(jwt), courseId)) {
            return error(403, "Buy this course to take its quiz");
        }

        List<Map<String, Object>> questions = new ArrayList<>();
        for (QuizQuestion q : questionsOf(courseId)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", q.getId());
            item.put("question", q.getQuestionText());
            item.put("options", optionsOf(q));
            questions.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("passPercent", PASS_PERCENT);
        result.put("questions", questions);
        return ResponseEntity.ok(result);
    }

    // Quiz submit: score backend nikalta hai
    @PostMapping("/me/courses/{courseId}/quiz/attempt")
    @Transactional
    public ResponseEntity<Object> attempt(
            @PathVariable Long courseId,
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal Jwt jwt) {

        String email = emailOf(jwt);

        if (!hasActiveAccess(email, courseId)) {
            return error(403, "Buy this course to take its quiz");
        }

        List<QuizQuestion> questions = questionsOf(courseId);
        if (questions.isEmpty()) {
            return error(400, "This course has no quiz yet");
        }

        Map<?, ?> answers = body.get("answers") instanceof Map<?, ?> given
                ? given : Map.of();

        int correctCount = 0;
        List<Map<String, Object>> review = new ArrayList<>();

        for (QuizQuestion q : questions) {
            Object rawAnswer = answers.get(String.valueOf(q.getId()));
            int chosen = rawAnswer instanceof Number number
                    ? number.intValue() : -1;
            boolean correct = chosen == q.getCorrectIndex();

            if (correct) {
                correctCount++;
            }

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("questionId", q.getId());
            row.put("yourIndex", chosen);
            row.put("correctIndex", q.getCorrectIndex());
            row.put("correct", correct);
            review.add(row);
        }

        int total = questions.size();
        int percent = Math.round(correctCount * 100f / total);
        boolean passed = percent >= PASS_PERCENT;

        QuizAttempt attempt = new QuizAttempt();
        attempt.setUserEmail(email);
        attempt.setCourseId(courseId);
        attempt.setCorrectCount(correctCount);
        attempt.setTotalQuestions(total);
        attempt.setScorePercent(percent);
        attempt.setPassed(passed);
        em.persist(attempt);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("correct", correctCount);
        result.put("total", total);
        result.put("scorePercent", percent);
        result.put("passed", passed);
        result.put("passPercent", PASS_PERCENT);
        result.put("review", review);
        return ResponseEntity.ok(result);
    }

    // Mere quiz results: courseId -> {bestPercent, passed, attempts}
    @GetMapping("/me/quiz-results")
    @Transactional(readOnly = true)
    public Map<Long, Map<String, Object>> results(
            @AuthenticationPrincipal Jwt jwt) {

        List<QuizAttempt> attempts = em.createQuery(
                "select a from QuizAttempt a "
                + "where lower(a.userEmail) = :email order by a.id",
                QuizAttempt.class)
            .setParameter("email", emailOf(jwt))
            .getResultList();

        Map<Long, Map<String, Object>> result = new LinkedHashMap<>();

        for (QuizAttempt a : attempts) {
            Map<String, Object> item = result.computeIfAbsent(
                a.getCourseId(), id -> {
                    Map<String, Object> fresh = new LinkedHashMap<>();
                    fresh.put("bestPercent", 0);
                    fresh.put("passed", false);
                    fresh.put("attempts", 0);
                    return fresh;
                });

            item.put("bestPercent",
                Math.max((Integer) item.get("bestPercent"), a.getScorePercent()));
            item.put("passed", (Boolean) item.get("passed") || a.isPassed());
            item.put("attempts", (Integer) item.get("attempts") + 1);
        }
        return result;
    }
}