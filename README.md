# LearningHub — Spring Boot Backend API

Backend REST API for **LearningHub**, an online learning management system built with Java and Spring Boot. It handles users, students, courses, lessons, course validity, student enrollments, learning progress, certificates, quizzes, and payments secured with JWT and Spring Security.

## Tech Stack
- **Language:** Java
- **Framework:** Spring Boot, Spring Security
- **Authentication:** JSON Web Tokens (`JwtConfig`, `SecurityConfig`)
- **Build Tool:** Apache Maven (`pom.xml`, Maven Wrapper)

## Project Structure & Core Modules
- **Auth & Security:** `JwtConfig`, `SecurityConfig`, `GlobalExceptionHandler`
- **User & Role Controllers:** `PublicController`, `UserController`, `StudentController`, `AdminController`, `ProfileController`
- **Courses & Lessons:** `Course`, `CourseController`, `CourseService`, `CourseRepository`, `CourseValidity`, `CourseValidityController`, `Lesson`, `LessonController`, `LessonProgress`
- **Enrollment, Learning & Certificates:** `Enrollment`, `EnrollmentController`, `EnrollmentService`, `EnrollmentRepository`, `MyLearningController`, `ProgressController`, `CourseCertificate`
- **Quizzes & Payments:** `QuizQuestion`, `QuizAttempt`, `QuizController`, `Payment`, `PaymentController`
- **Core Entities, Repositories & Services:** `AppUser`, `Student`, `UserRepository`, `StudentRepository`, `UserService`, `StudentService`
- **Configuration:** `src/main/resources/application.properties`

## Getting Started Locally

### Prerequisites
- JDK (matching your `pom.xml` setup)
- Maven (or use the included `./mvnw` / `mvnw.cmd`)
- Database configured in `src/main/resources/application.properties`

### Run the Application
1. Clone the repository:
   ```bash
   git clone [https://github.com/akhan921571-hash/LearningHub.git](https://github.com/akhan921571-hash/LearningHub.git)
   cd LearningHub
