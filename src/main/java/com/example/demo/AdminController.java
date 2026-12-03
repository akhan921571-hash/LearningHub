package com.example.demo;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

// Sirf ADMIN ke liye (SecurityConfig: /admin/** = hasRole ADMIN)
@RestController
@RequestMapping("/admin")
public class AdminController {

    @PersistenceContext
    private EntityManager em;

    // Sample quiz: {course ka title, sawal, A, B, C, D, sahi option (0-3)}
    private static final String[][] SAMPLE_QUIZ = {
        {"Java Full Stack", "Which keyword is used to create an object in Java?", "this", "static", "new", "final", "2"},
        {"Java Full Stack", "Which of these is NOT a primitive data type in Java?", "int", "String", "boolean", "double", "1"},
        {"Java Full Stack", "What does JVM stand for?", "Java Variable Method", "Joint Virtual Memory", "Java Verified Module", "Java Virtual Machine", "3"},
        {"Java Full Stack", "Which annotation marks the main class of a Spring Boot application?", "@SpringBootApplication", "@Entity", "@Service", "@Repository", "0"},
        {"Java Full Stack", "Which HTTP method is normally used to create a new resource in a REST API?", "GET", "POST", "DELETE", "OPTIONS", "1"},
        {"Web Development", "Which HTML tag is used to create a hyperlink?", "<link>", "<a>", "<href>", "<url>", "1"},
        {"Web Development", "Which CSS property changes the text color of an element?", "font-style", "background", "color", "text-align", "2"},
        {"Web Development", "Which keyword declares a block-scoped variable in modern JavaScript?", "let", "var", "def", "dim", "0"},
        {"Web Development", "What does CSS stand for?", "Creative Style Sheets", "Cascading Style Sheets", "Computer Style Syntax", "Colorful Style Sheets", "1"},
        {"Web Development", "Which method adds an element to the end of a JavaScript array?", "pop()", "shift()", "unshift()", "push()", "3"},
        {"React JS", "What is JSX?", "A database query language", "A syntax extension that lets you write HTML-like code in JavaScript", "A CSS framework", "A testing library", "1"},
        {"React JS", "Which hook is used to add state to a function component?", "useEffect", "useRef", "useState", "useMemo", "2"},
        {"React JS", "Which hook runs side effects such as fetching data after render?", "useEffect", "useState", "useContext", "useReducer", "0"},
        {"React JS", "How do you pass data from a parent component to a child component?", "Using CSS variables", "Using props", "Using HTML forms", "Using localStorage only", "1"},
        {"React JS", "Why do list items in React need a unique key prop?", "To style each item differently", "To make the list load faster from the server", "To help React identify which items changed", "To enable form validation", "2"},
        {"Java Programming", "Which concept lets a class acquire the properties of another class?", "Encapsulation", "Inheritance", "Polymorphism", "Abstraction", "1"},
        {"Java Programming", "What is the entry point method of a Java program?", "start()", "run()", "main()", "init()", "2"},
        {"Java Programming", "Which keyword is used to inherit a class in Java?", "extends", "implements", "inherits", "super", "0"},
        {"Java Programming", "Which collection does NOT allow duplicate elements?", "ArrayList", "LinkedList", "Vector", "HashSet", "3"},
        {"Java Programming", "What is the default value of an int instance variable in Java?", "null", "0", "1", "undefined", "1"},
        {"Data Analytics", "Which Python library is mainly used for working with data tables (DataFrames)?", "Pandas", "Flask", "Django", "Pygame", "0"},
        {"Data Analytics", "Which library is commonly used to create charts and plots in Python?", "Requests", "NumPy", "Matplotlib", "BeautifulSoup", "2"},
        {"Data Analytics", "What does the mean of a set of numbers represent?", "The most frequent value", "The middle value", "The difference of the largest and smallest", "The sum divided by the count", "3"},
        {"Data Analytics", "Which SQL clause is used to filter rows?", "ORDER BY", "WHERE", "GROUP BY", "LIMIT", "1"},
        {"Data Analytics", "What is data cleaning?", "Deleting the whole dataset", "Fixing or removing incorrect, duplicate or missing data", "Making charts look prettier", "Encrypting data", "1"},
        {"BCA", "Which of these is an example of an operating system?", "Windows", "Python", "HTML", "MySQL", "0"},
        {"BCA", "What does RAM stand for?", "Read Access Memory", "Random Access Memory", "Rapid Application Module", "Run And Maintain", "1"},
        {"BCA", "Which of these is a high-level programming language?", "Binary code", "Machine code", "Python", "Hexadecimal", "2"},
        {"BCA", "Which device is an input device?", "Monitor", "Printer", "Speaker", "Keyboard", "3"},
        {"BCA", "What is the binary representation of the decimal number 5?", "110", "100", "101", "111", "2"}
    };

    // Sample lessons: {course ka title, lesson ka title, type, link, number}
    private static final String[][] SAMPLE_LESSONS = {
        {"Java Full Stack", "Java Programming for Beginners", "VIDEO", "https://www.youtube.com/watch?v=A74TOX803D0", "1"},
        {"Java Full Stack", "Java Full Course for Free", "VIDEO", "https://www.youtube.com/watch?v=xk4_1vDrzzo", "2"},
        {"Java Full Stack", "Java Full Course (Complete)", "VIDEO", "https://www.youtube.com/watch?v=LBqE4YOvhyc", "3"},
        {"Java Full Stack", "Notes: Learn Java Programming", "NOTES", "https://www.freecodecamp.org/news/learn-java-programming/", "4"},
        {"Java Full Stack", "Notes: The Java Handbook", "NOTES", "https://www.freecodecamp.org/news/the-java-handbook/", "5"},
        {"Java Full Stack", "Notes: Java for Absolute Beginners", "NOTES", "https://www.freecodecamp.org/news/java-for-absolute-beginners-full-course/", "6"},
        {"Web Development", "HTML and CSS Full Course", "VIDEO", "https://www.youtube.com/watch?v=mU6anWqZJcc", "1"},
        {"Web Development", "JavaScript Full Course for Beginners", "VIDEO", "https://www.youtube.com/watch?v=PkZNo7MFNFg", "2"},
        {"Web Development", "Frontend Web Developer Bootcamp", "VIDEO", "https://www.freecodecamp.org/news/frontend-web-developer-bootcamp/", "3"},
        {"Web Development", "Notes: JavaScript for Beginners", "NOTES", "https://www.freecodecamp.org/news/learn-javascript-for-beginners/", "4"},
        {"Web Development", "Notes: Become a Full-Stack Developer", "NOTES", "https://www.freecodecamp.org/news/become-a-full-stack-developer-and-get-a-job/", "5"},
        {"Web Development", "Notes: Free Web Development Courses Guide", "NOTES", "https://www.freecodecamp.org/news/learn-web-development-free-full-stack-developer-courses-for-beginners", "6"},
        {"React JS", "React Full Course (10 hours)", "VIDEO", "https://www.freecodecamp.org/news/react-10-hour-course/", "1"},
        {"React JS", "React Course for Beginners (Project Based)", "VIDEO", "https://www.freecodecamp.org/news/learn-react-from-three-all-star-instructors/", "2"},
        {"React JS", "React by Building 8 Projects", "VIDEO", "https://www.freecodecamp.org/news/free-react-course-2022/", "3"},
        {"React JS", "Managing State in React", "VIDEO", "https://www.freecodecamp.org/news/how-to-manage-state-in-react", "4"},
        {"React JS", "Notes: React for Beginners Handbook", "NOTES", "https://www.freecodecamp.org/news/react-for-beginners-handbook/", "5"},
        {"React JS", "Notes: JavaScript for Beginners", "NOTES", "https://www.freecodecamp.org/news/learn-javascript-for-beginners/", "6"},
        {"Java Programming", "Java Full Course 2025", "VIDEO", "https://www.youtube.com/watch?v=xTtL8E4LzTQ", "1"},
        {"Java Programming", "Java Programming for Beginners", "VIDEO", "https://www.youtube.com/watch?v=A74TOX803D0", "2"},
        {"Java Programming", "Java Full Course", "VIDEO", "https://www.youtube.com/watch?v=LBqE4YOvhyc", "3"},
        {"Java Programming", "Notes: Learn the Basics of Java", "NOTES", "https://www.freecodecamp.org/news/learn-the-basics-of-java-programming/", "4"},
        {"Java Programming", "Notes: The Java Handbook", "NOTES", "https://www.freecodecamp.org/news/the-java-handbook/", "5"},
        {"Java Programming", "Notes: Functional Programming in Java", "NOTES", "https://www.freecodecamp.org/news/functional-programming-in-java-course/", "6"},
        {"Data Analytics", "Analyze Data with Python Pandas", "VIDEO", "https://www.freecodecamp.org/news/how-to-analyze-data-with-python-pandas/", "1"},
        {"Data Analytics", "Python Data Science Course (Matplotlib, Pandas, NumPy)", "VIDEO", "https://www.freecodecamp.org/news/python-data-science-course-matplotlib-pandas-numpy", "2"},
        {"Data Analytics", "Data Analysis with Python for Excel Users", "VIDEO", "https://www.freecodecamp.org/news/data-analysis-with-python-for-excel-users-course", "3"},
        {"Data Analytics", "Notes: The Python Handbook", "NOTES", "https://www.freecodecamp.org/news/the-python-handbook/", "4"},
        {"Data Analytics", "Notes: Python Code Examples", "NOTES", "https://www.freecodecamp.org/news/python-code-examples-sample-script-coding-tutorial-for-beginners/", "5"},
        {"Data Analytics", "Notes: Data Analysis with Python Outline", "NOTES", "https://www.freecodecamp.org/news/free-live-course-data-analysis-with-python/", "6"},
        {"BCA", "Programming Fundamentals (Java)", "VIDEO", "https://www.youtube.com/watch?v=xk4_1vDrzzo", "1"},
        {"BCA", "HTML and CSS Full Course", "VIDEO", "https://www.youtube.com/watch?v=mU6anWqZJcc", "2"},
        {"BCA", "JavaScript Full Course", "VIDEO", "https://www.youtube.com/watch?v=PkZNo7MFNFg", "3"},
        {"BCA", "Notes: What is Programming?", "NOTES", "https://www.freecodecamp.org/news/what-is-programming-tutorial-for-beginners/", "4"},
        {"BCA", "Notes: Learn to Code Handbook", "NOTES", "https://www.freecodecamp.org/news/learn-to-code-book/", "5"},
        {"BCA", "Notes: The Python Handbook", "NOTES", "https://www.freecodecamp.org/news/the-python-handbook/", "6"}
    };

    // Kisne kaunsa course kharida
    @GetMapping("/purchases")
    @Transactional(readOnly = true)
    public Map<String, Object> purchases() {

        List<Payment> payments = em.createQuery(
                "select p from Payment p where p.status = 'PAID' "
                + "order by p.id desc", Payment.class)
            .getResultList();

        Map<Long, String> titles = new HashMap<>();
        for (Object[] row : em.createQuery(
                "select c.id, c.title from Course c", Object[].class)
                .getResultList()) {
            titles.put(((Number) row[0]).longValue(), String.valueOf(row[1]));
        }

        Map<String, String> names = new HashMap<>();
        for (Object[] row : em.createQuery(
                "select lower(u.email), u.name from AppUser u",
                Object[].class).getResultList()) {
            names.put(String.valueOf(row[0]), String.valueOf(row[1]));
        }

        Instant now = Instant.now();
        double totalRevenue = 0;
        List<Map<String, Object>> items = new ArrayList<>();

        for (Payment p : payments) {
            String email = p.getUserEmail().toLowerCase();

            String studentName = p.getUserName() != null
                ? p.getUserName()
                : names.getOrDefault(email, email);

            Instant paidAt = p.getPaidAt() != null
                ? p.getPaidAt() : p.getCreatedAt();

            double amount = p.getAmountPaise() / 100.0;
            totalRevenue += amount;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", p.getId());
            item.put("studentName", studentName);
            item.put("email", email);
            item.put("courseId", p.getCourseId());
            item.put("courseTitle",
                titles.getOrDefault(p.getCourseId(), "Deleted course"));
            item.put("amount", amount);
            item.put("paidAt", paidAt == null ? null : paidAt.toString());
            item.put("expiresAt",
                p.getExpiresAt() == null ? null : p.getExpiresAt().toString());
            item.put("active",
                p.getExpiresAt() == null || p.getExpiresAt().isAfter(now));
            items.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("count", items.size());
        result.put("totalRevenue", totalRevenue);
        result.put("items", items);
        return result;
    }

    private long countOf(String jpql) {
        return em.createQuery(jpql, Long.class).getSingleResult();
    }

    // Reports: kamai, top courses, mahine ka chart
    @GetMapping("/reports")
    @Transactional(readOnly = true)
    public Map<String, Object> reports() {

        List<Payment> payments = em.createQuery(
                "select p from Payment p where p.status = 'PAID'",
                Payment.class)
            .getResultList();

        Map<Long, String> titles = new HashMap<>();
        for (Object[] row : em.createQuery(
                "select c.id, c.title from Course c", Object[].class)
                .getResultList()) {
            titles.put(((Number) row[0]).longValue(), String.valueOf(row[1]));
        }

        ZoneId zone = ZoneId.of("Asia/Kolkata");
        Instant now = Instant.now();

        // pichhle 6 mahine
        Map<String, double[]> months = new LinkedHashMap<>();
        YearMonth current = YearMonth.now(zone);
        for (int i = 5; i >= 0; i--) {
            months.put(current.minusMonths(i).toString(), new double[2]);
        }

        double totalRevenue = 0;
        int active = 0;
        int expired = 0;
        Map<Long, double[]> perCourse = new HashMap<>();

        for (Payment p : payments) {
            double amount = p.getAmountPaise() / 100.0;
            totalRevenue += amount;

            if (p.getExpiresAt() == null || p.getExpiresAt().isAfter(now)) {
                active++;
            } else {
                expired++;
            }

            double[] course = perCourse.computeIfAbsent(
                p.getCourseId(), key -> new double[2]);
            course[0]++;
            course[1] += amount;

            Instant when = p.getPaidAt() != null
                ? p.getPaidAt() : p.getCreatedAt();

            if (when != null) {
                double[] month = months.get(
                    YearMonth.from(when.atZone(zone)).toString());
                if (month != null) {
                    month[0]++;
                    month[1] += amount;
                }
            }
        }

        List<Map<String, Object>> topCourses = new ArrayList<>();
        perCourse.entrySet().stream()
            .sorted(Comparator.comparingDouble(
                (Map.Entry<Long, double[]> e) -> e.getValue()[1]).reversed())
            .limit(5)
            .forEach(e -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("title",
                    titles.getOrDefault(e.getKey(), "Deleted course"));
                item.put("purchases", (int) e.getValue()[0]);
                item.put("revenue", e.getValue()[1]);
                topCourses.add(item);
            });

        List<Map<String, Object>> monthly = new ArrayList<>();
        for (Map.Entry<String, double[]> e : months.entrySet()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("month", e.getKey());
            item.put("purchases", (int) e.getValue()[0]);
            item.put("revenue", e.getValue()[1]);
            monthly.add(item);
        }

        long attempts = countOf("select count(a) from QuizAttempt a");
        long passedAttempts = countOf(
            "select count(a) from QuizAttempt a where a.passed = true");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalRevenue", totalRevenue);
        result.put("totalPurchases", payments.size());
        result.put("activePurchases", active);
        result.put("expiredPurchases", expired);
        result.put("students",
            countOf("select count(u) from AppUser u where u.role = 'USER'"));
        result.put("courses", countOf("select count(c) from Course c"));
        result.put("lessons", countOf("select count(l) from Lesson l"));
        result.put("certificates",
            countOf("select count(c) from CourseCertificate c"));
        result.put("quizAttempts", attempts);
        result.put("quizPassRate",
            attempts == 0 ? 0 : Math.round(passedAttempts * 100f / attempts));
        result.put("topCourses", topCourses);
        result.put("monthly", monthly);
        return result;
    }

    // Ek click mein sample quiz sawal daalo (har course ke 5 sawal)
    @PostMapping("/seed-quiz")
    @Transactional
    public ResponseEntity<Object> seedQuiz() {

        Set<String> titles = new LinkedHashSet<>();
        for (String[] row : SAMPLE_QUIZ) {
            titles.add(row[0]);
        }

        int created = 0;
        List<String> missing = new ArrayList<>();

        for (String title : titles) {
            List<Long> courseIds = em.createQuery(
                    "select c.id from Course c where c.title = :t", Long.class)
                .setParameter("t", title)
                .getResultList();

            if (courseIds.isEmpty()) {
                missing.add(title);
                continue;
            }

            for (Long courseId : courseIds) {
                // purane sawal hata do, taaki double na hon
                em.createQuery(
                        "delete from QuizQuestion q where q.courseId = :cid")
                    .setParameter("cid", courseId)
                    .executeUpdate();

                int order = 0;

                for (String[] row : SAMPLE_QUIZ) {
                    if (!row[0].equals(title)) {
                        continue;
                    }

                    order++;

                    QuizQuestion q = new QuizQuestion();
                    q.setCourseId(courseId);
                    q.setQuestionText(row[1]);
                    q.setOptionA(row[2]);
                    q.setOptionB(row[3]);
                    q.setOptionC(row[4]);
                    q.setOptionD(row[5]);
                    q.setCorrectIndex(Integer.parseInt(row[6]));
                    q.setSortOrder(order);
                    em.persist(q);
                    created++;
                }
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("created", created);
        result.put("missingCourses", missing);
        result.put("message", created + " quiz questions added."
            + (missing.isEmpty() ? "" : " Courses not found: " + missing));
        return ResponseEntity.ok(result);
    }

    // Ek click mein sample lessons daalo (har course ke 6 lessons)
    @PostMapping("/seed-lessons")
    @Transactional
    public ResponseEntity<Object> seedLessons() {

        Set<String> titles = new LinkedHashSet<>();
        for (String[] row : SAMPLE_LESSONS) {
            titles.add(row[0]);
        }

        int created = 0;
        List<String> missing = new ArrayList<>();

        for (String title : titles) {
            List<Long> courseIds = em.createQuery(
                    "select c.id from Course c where c.title = :t", Long.class)
                .setParameter("t", title)
                .getResultList();

            if (courseIds.isEmpty()) {
                missing.add(title);
                continue;
            }

            for (Long courseId : courseIds) {
                // purane lessons hata do, taaki double na hon
                em.createQuery("delete from Lesson l where l.courseId = :cid")
                    .setParameter("cid", courseId)
                    .executeUpdate();

                for (String[] row : SAMPLE_LESSONS) {
                    if (!row[0].equals(title)) {
                        continue;
                    }

                    Lesson lesson = new Lesson();
                    lesson.setCourseId(courseId);
                    lesson.setTitle(row[1]);
                    lesson.setType(row[2]);
                    lesson.setUrl(row[3]);
                    lesson.setSortOrder(Integer.parseInt(row[4]));
                    em.persist(lesson);
                    created++;
                }
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("created", created);
        result.put("missingCourses", missing);
        result.put("message", created + " lessons added."
            + (missing.isEmpty() ? "" : " Courses not found: " + missing));
        return ResponseEntity.ok(result);
    }
}