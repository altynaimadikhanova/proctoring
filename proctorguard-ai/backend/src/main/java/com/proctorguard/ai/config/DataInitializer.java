package com.proctorguard.ai.config;

import com.proctorguard.ai.entity.Exam;
import com.proctorguard.ai.entity.Question;
import com.proctorguard.ai.entity.User;
import com.proctorguard.ai.enums.Role;
import com.proctorguard.ai.repository.ExamRepository;
import com.proctorguard.ai.repository.QuestionRepository;
import com.proctorguard.ai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {
    private final UserRepository userRepository;
    private final ExamRepository examRepository;
    private final QuestionRepository questionRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        User admin = getOrCreateUser("System Admin", "admin@example.com", Role.ADMIN);
        User teacher = getOrCreateUser("Course Teacher", "teacher@example.com", Role.TEACHER);
        getOrCreateUser("Student One", "student@example.com", Role.STUDENT);
        getOrCreateUser("Student Two", "student2@example.com", Role.STUDENT);

        Exam exam = getOrCreateActiveExamForTeacher(teacher);
        ensureDemoQuestions(exam);

        if (admin.getId() == null || teacher.getId() == null || exam.getId() == null) {
            throw new IllegalStateException("Seed data setup failed");
        }
    }

    private Question question(Exam exam, String text, String a, String b, String c, String d, String correct) {
        return Question.builder()
                .exam(exam)
                .questionText(text)
                .optionA(a)
                .optionB(b)
                .optionC(c)
                .optionD(d)
                .correctAnswer(correct)
                .build();
    }

    private User getOrCreateUser(String fullName, String email, Role role) {
        Optional<User> existing = userRepository.findByEmail(email);
        if (existing.isPresent()) {
            return existing.get();
        }
        return userRepository.save(User.builder()
                .fullName(fullName)
                .email(email)
                .password(passwordEncoder.encode("password123"))
                .role(role)
                .createdAt(LocalDateTime.now())
                .build());
    }

    private Exam getOrCreateActiveExamForTeacher(User teacher) {
        List<Exam> teacherExams = examRepository.findByTeacher(teacher);
        if (!teacherExams.isEmpty()) {
            Exam first = teacherExams.get(0);
            if (!first.isActive()) {
                first.setActive(true);
                return examRepository.save(first);
            }
            return first;
        }
        return examRepository.save(Exam.builder()
                .title("Java Fundamentals Exam")
                .description("Seed exam for ProctorGuard AI")
                .durationMinutes(30)
                .teacher(teacher)
                .createdAt(LocalDateTime.now())
                .isActive(true)
                .build());
    }

    private void ensureDemoQuestions(Exam exam) {
        List<Question> existing = questionRepository.findByExam(exam);
        if (existing.size() >= 5) {
            return;
        }
        List<Question> questions = List.of(
                question(exam, "Which keyword creates inheritance in Java?", "extends", "implements", "inherits", "super", "A"),
                question(exam, "What is JVM?", "Java Variable Machine", "Java Virtual Machine", "Joint Virtual Method", "None", "B"),
                question(exam, "Which collection does not allow duplicates?", "List", "ArrayList", "Set", "Queue", "C"),
                question(exam, "HTTP status for success?", "404", "500", "301", "200", "D"),
                question(exam, "Which is immutable in Java?", "StringBuilder", "String", "ArrayList", "HashMap", "B")
        );
        questionRepository.saveAll(questions);
    }
}
