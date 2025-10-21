// src/main/java/com/quizplatform/quiz/config/DevSeed.java
package com.quizplatform.quiz.config;

import com.quizplatform.quiz.dto.Role;
import com.quizplatform.quiz.dto.attempt.Status;
import com.quizplatform.quiz.entity.*;
import com.quizplatform.quiz.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DevSeed {

    @Bean
    CommandLineRunner seed(
            CategoryRepository categoryRepo,
            UserRepository userRepo,
            QuizRepository quizRepo,
            QuestionRepository questionRepo,
            QuestionOptionRepository optionRepo,
            AttemptRepository attemptRepo,
            AttemptAnswerRepository answerRepo
    ) {
        return args -> {
            // Ensure a teacher and a student exist (adjust emails if you have different users)
            var teacher = userRepo.findByEmail("teacher@quiz.com").orElseGet(() ->
                    userRepo.save(User.builder()
                            .name("Teacher")
                            .email("teacher@quiz.com")
                            .password("$2a$10$exampleHash") // dummy encoded
                            .role(Role.TEACHER)
                            .build())
            );

            var student = userRepo.findByEmail("student@quiz.com").orElseGet(() ->
                    userRepo.save(User.builder()
                            .name("Student")
                            .email("student@quiz.com")
                            .password("$2a$10$exampleHash")
                            .role(Role.STUDENT)
                            .build())
            );

            // 1) Category
            var category = categoryRepo.findByName("Programming").orElseGet(() ->
                    categoryRepo.save(
                            com.quizplatform.quiz.entity.Category.builder()
                                    .name("Programming")
                                    .description("All programming quizzes")
                                    .build()
                    )
            );

            // 2) Quiz
            var quiz = Quiz.builder()
                    .title("Java Basics")
                    .description("Basics of Java")
                    .category(category)
                    .createdBy(teacher)
                    .published(true)
                    .durationMinutes(15)
                    .totalMarks(2)
                    .build();

            // 3) Questions + Options (with cascade via quiz.addQuestion and q.addOption)
            var q1 = Question.builder()
                    .text("Which of the following are primitive types?")
                    .type(Question.Type.MULTIPLE_CHOICE)
                    .marks(1)
                    .position(1)
                    .build();
            q1.addOption(QuestionOption.builder().text("int").correct(true).position(1).build());
            q1.addOption(QuestionOption.builder().text("String").correct(false).position(2).build());
            q1.addOption(QuestionOption.builder().text("boolean").correct(true).position(3).build());

            var q2 = Question.builder()
                    .text("Which keyword is used to inherit a class?")
                    .type(Question.Type.SINGLE_CHOICE)
                    .marks(1)
                    .position(2)
                    .build();
            q2.addOption(QuestionOption.builder().text("implements").correct(false).position(1).build());
            q2.addOption(QuestionOption.builder().text("extends").correct(true).position(2).build());
            q2.addOption(QuestionOption.builder().text("inherit").correct(false).position(3).build());

            quiz.addQuestion(q1);
            quiz.addQuestion(q2);

            // Persist quiz (cascades questions and options)
            quiz = quizRepo.save(quiz);

            // Reload options for attempt linking
            var q1Saved = questionRepo.findByQuizIdOrderByPositionAsc(quiz.getId()).get(0);
            var q2Saved = questionRepo.findByQuizIdOrderByPositionAsc(quiz.getId()).get(1);
            var q1Opts = optionRepo.findByQuestionIdOrderByPositionAsc(q1Saved.getId());
            var q2Opts = optionRepo.findByQuestionIdOrderByPositionAsc(q2Saved.getId());

            // 4) Attempt by student with selected options
            var attempt = Attempt.builder()
                    .quiz(quiz)
                    .user(student)
                    .status(Status.IN_PROGRESS)
                    .build();
            attempt = attemptRepo.save(attempt);

            // Select int and boolean for Q1, and extends for Q2
            var a1 = AttemptAnswer.builder().attempt(attempt).question(q1Saved).build();
            a1.getSelectedOptions().add(q1Opts.get(0)); // int
            a1.getSelectedOptions().add(q1Opts.get(2)); // boolean

            var a2 = AttemptAnswer.builder().attempt(attempt).question(q2Saved).build();
            a2.getSelectedOptions().add(q2Opts.get(1)); // extends

            answerRepo.save(a1);
            answerRepo.save(a2);

            // Mark submit
            attempt.setStatus(Status.SUBMITTED);
            attempt.setSubmittedAt(java.time.LocalDateTime.now());
            attemptRepo.save(attempt);

            System.out.println("Seeded Quiz id=" + quiz.getId() + " with questions+options");
            System.out.println("Created Attempt id=" + attempt.getId() + " with selected options");
        };
    }
}
