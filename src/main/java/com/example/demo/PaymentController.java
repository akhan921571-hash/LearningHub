package com.example.demo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import com.example.demo.entity.Student;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

// Razorpay payment: order banao -> student pay kare -> backend verify kare
@RestController
@RequestMapping("/me/pay")
public class PaymentController {

    @PersistenceContext
    private EntityManager em;

    // Windows environment variables se aate hain (code mein key nahi hoti)
    @Value("${RAZORPAY_KEY_ID:}")
    private String keyId;

    @Value("${RAZORPAY_KEY_SECRET:}")
    private String keySecret;

    // Razorpay keys na ho to mock (demo) payment chalta hai
    private boolean isMockMode() {
        return keyId.isBlank() || keySecret.isBlank();
    }

    private ResponseEntity<Object> error(int status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }

    private long countPaid(String email, Long courseId) {
        return em.createQuery(
                "select count(p) from Payment p "
                + "where lower(p.userEmail) = :email "
                + "and p.courseId = :cid and p.status = 'PAID' "
                + "and (p.expiresAt is null or p.expiresAt > :now)",
                Long.class)
            .setParameter("email", email)
            .setParameter("cid", courseId)
            .setParameter("now", Instant.now())
            .getSingleResult();
    }

    // Step 1: Razorpay order banao
    @PostMapping("/order/{courseId}")
    @Transactional
    public ResponseEntity<Object> createOrder(
            @PathVariable Long courseId,
            @AuthenticationPrincipal Jwt jwt) {

        String email = jwt.getSubject().trim().toLowerCase();

        if (em.find(Course.class, courseId) == null) {
            return error(404, "Course not found");
        }

        if (countPaid(email, courseId) > 0) {
            return error(409, "You have already purchased this course");
        }

        // Price hamesha database se, frontend ki baat pe bharosa nahi
        Object priceValue = em.createQuery(
                "select c.price from Course c where c.id = :id")
            .setParameter("id", courseId)
            .getSingleResult();

        long amountPaise;
        try {
            amountPaise = new BigDecimal(String.valueOf(priceValue))
                .multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
        } catch (Exception e) {
            return error(400, "Invalid course price");
        }

        if (amountPaise < 100) {
            return error(400, "Course price must be at least Rs 1");
        }

        // MOCK MODE: asli paise nahi, sirf demo order
        if (isMockMode()) {
            String mockOrderId = "mock_order_" + UUID.randomUUID();

            Payment mockPayment = new Payment();
            mockPayment.setUserEmail(email);
            mockPayment.setUserName(jwt.getClaimAsString("name"));
            mockPayment.setCourseId(courseId);
            mockPayment.setOrderId(mockOrderId);
            mockPayment.setAmountPaise(amountPaise);
            em.persist(mockPayment);

            Map<String, Object> mockResult = new LinkedHashMap<>();
            mockResult.put("mock", true);
            mockResult.put("orderId", mockOrderId);
            mockResult.put("amount", amountPaise);
            mockResult.put("currency", "INR");
            return ResponseEntity.ok(mockResult);
        }

        String orderId;
        try {
            Map<String, Object> body = Map.of(
                "amount", amountPaise,
                "currency", "INR",
                "receipt", "course_" + courseId + "_" + System.currentTimeMillis()
            );

            Map<?, ?> response = RestClient.create()
                .post()
                .uri("https://api.razorpay.com/v1/orders")
                .headers(h -> h.setBasicAuth(keyId, keySecret))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

            orderId = String.valueOf(response.get("id"));
        } catch (Exception e) {
            return error(502, "Unable to start the payment. "
                    + "Check the Razorpay keys and try again.");
        }

        Payment payment = new Payment();
        payment.setUserEmail(email);
        payment.setUserName(jwt.getClaimAsString("name"));
        payment.setCourseId(courseId);
        payment.setOrderId(orderId);
        payment.setAmountPaise(amountPaise);
        em.persist(payment);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", orderId);
        result.put("amount", amountPaise);
        result.put("currency", "INR");
        result.put("keyId", keyId);
        return ResponseEntity.ok(result);
    }

    // Step 2: payment ke baad signature verify karo, phir course unlock
    @PostMapping("/verify")
    @Transactional
    public ResponseEntity<Object> verify(
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal Jwt jwt) {

        String orderId = body.get("orderId");
        String paymentId = body.get("paymentId");
        String signature = body.get("signature");

        if (orderId == null || paymentId == null || signature == null
                || orderId.isBlank() || paymentId.isBlank()
                || signature.isBlank()) {
            return error(400, "Missing payment details");
        }

        String email = jwt.getSubject().trim().toLowerCase();

        List<Payment> found = em.createQuery(
                "select p from Payment p where p.orderId = :oid "
                + "and lower(p.userEmail) = :email", Payment.class)
            .setParameter("oid", orderId)
            .setParameter("email", email)
            .getResultList();

        if (found.isEmpty()) {
            return error(404, "Payment order not found");
        }

        Payment payment = found.get(0);

        if ("PAID".equals(payment.getStatus())) {
            return ResponseEntity.ok(Map.of("message", "Already paid"));
        }

        boolean valid = isMockMode()
                ? orderId.startsWith("mock_order_")
                : isValidSignature(orderId, paymentId, signature);

        if (!valid) {
            return error(400, "Payment verification failed");
        }

        payment.setStatus("PAID");
        payment.setPaymentId(paymentId);

        // Access kab tak: course ki validity (mahine) ke hisaab se
        Instant paidAt = Instant.now();
        payment.setPaidAt(paidAt);

        List<Integer> monthsList = em.createQuery(
                "select v.months from CourseValidity v "
                + "where v.courseId = :cid", Integer.class)
            .setParameter("cid", payment.getCourseId())
            .getResultList();

        if (!monthsList.isEmpty() && monthsList.get(0) != null
                && monthsList.get(0) > 0) {
            payment.setExpiresAt(
                ZonedDateTime.ofInstant(paidAt, ZoneOffset.UTC)
                    .plusMonths(monthsList.get(0))
                    .toInstant());
        }

        createEnrollment(email, jwt.getClaimAsString("name"),
                payment.getCourseId());

        return ResponseEntity.ok(Map.of("message", "Payment successful"));
    }

    // Razorpay signature = HMAC_SHA256(orderId + "|" + paymentId, secret)
    private boolean isValidSignature(
            String orderId, String paymentId, String signature) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));

            String expected = HexFormat.of().formatHex(
                mac.doFinal((orderId + "|" + paymentId)
                    .getBytes(StandardCharsets.UTF_8)));

            return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }

    // Payment ke baad enrollment record banao
    private void createEnrollment(String email, String name, Long courseId) {
        Course course = em.find(Course.class, courseId);

        List<Student> found = em.createQuery(
                "select s from Student s "
                + "where lower(s.email) = :email order by s.id",
                Student.class)
            .setParameter("email", email)
            .setMaxResults(1)
            .getResultList();

        Student student;
        if (found.isEmpty()) {
            student = new Student();
            student.setName(name);
            student.setEmail(email);
            student.setBranch("Not set");
            student.setSemester(1);
            em.persist(student);
        } else {
            student = found.get(0);
        }

        Long already = em.createQuery(
                "select count(e) from Enrollment e "
                + "where e.student.id = :sid and e.course.id = :cid",
                Long.class)
            .setParameter("sid", student.getId())
            .setParameter("cid", courseId)
            .getSingleResult();

        if (already == 0) {
            Enrollment enrollment = new Enrollment();
            enrollment.setStudent(student);
            enrollment.setCourse(course);
            em.persist(enrollment);
        }
    }
}