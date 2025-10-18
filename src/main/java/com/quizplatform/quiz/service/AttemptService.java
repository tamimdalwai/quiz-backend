// src/main/java/com/quizplatform/quiz/service/AttemptService.java
package com.quizplatform.quiz.service;

import com.quizplatform.quiz.dto.Role;
import com.quizplatform.quiz.dto.attempt.*;
import com.quizplatform.quiz.entity.*;
import com.quizplatform.quiz.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class AttemptService {

    private final AttemptRepository attemptRepo;
    private final AttemptAnswerRepository answerRepo;
    private final QuizRepository quizRepo;
    private final QuestionRepository questionRepo;
    private final QuestionOptionRepository optionRepo;
    private final UserRepository userRepo;

    public AttemptService(AttemptRepository attemptRepo, AttemptAnswerRepository answerRepo,
                          QuizRepository quizRepo, QuestionRepository questionRepo,
                          QuestionOptionRepository optionRepo, UserRepository userRepo) {
        this.attemptRepo = attemptRepo;
        this.answerRepo = answerRepo;
        this.quizRepo = quizRepo;
        this.questionRepo = questionRepo;
        this.optionRepo = optionRepo;
        this.userRepo = userRepo;
    }

    @Transactional
    public StartAttemptResponse startAttempt(String studentEmail, Long quizId) {
        var user = userRepo.findByEmail(studentEmail).orElseThrow(() -> new EntityNotFoundException("user"));
        if (user.getRole() != Role.STUDENT) throw new SecurityException("Only students can start attempts");

        var quiz = quizRepo.findById(quizId).orElseThrow(() -> new EntityNotFoundException("quiz"));
        if (!quiz.isPublished()) throw new IllegalStateException("Quiz not published");

        // Optional policy: enforce single in-progress attempt per user-quiz
        var existing = attemptRepo.findByQuizIdAndUserId(quizId, user.getId())
                .stream().filter(a -> a.getStatus() == Attempt.Status.IN_PROGRESS).findFirst();
        if (existing.isPresent()) {
            var a = existing.get();
            return StartAttemptResponse.builder().attemptId(a.getId()).quizId(quizId).status(a.getStatus().name()).build();
        }

        var attempt = Attempt.builder()
                .quiz(quiz)
                .user(user)
                .status(Attempt.Status.IN_PROGRESS)
                .score(null)
                .build();
        attempt = attemptRepo.save(attempt);
        return StartAttemptResponse.builder().attemptId(attempt.getId()).quizId(quizId).status(attempt.getStatus().name()).build();
    }

    @Transactional
    public SubmitAttemptResponse submitAttempt(String studentEmail, Long attemptId, SubmitAttemptRequest req) {
        var attempt = attemptRepo.findById(attemptId).orElseThrow(() -> new EntityNotFoundException("attempt"));
        if (!attempt.getUser().getEmail().equals(studentEmail)) throw new SecurityException("Not your attempt");
        if (attempt.getStatus() != Attempt.Status.IN_PROGRESS) throw new IllegalStateException("Attempt not in progress");

        // Clear previous answers if resubmitting (optional)
        answerRepo.findByAttemptId(attemptId).forEach(answerRepo::delete);

        // Persist answers
        Map<Long, AttemptAnswer> persisted = new HashMap<>();
        for (var item : Optional.ofNullable(req.getAnswers()).orElse(List.of())) {
            var question = questionRepo.findById(item.getQuestionId()).orElseThrow(() -> new EntityNotFoundException("question"));
            if (!question.getQuiz().getId().equals(attempt.getQuiz().getId())) {
                throw new SecurityException("Question not in this quiz");
            }
            var ans = AttemptAnswer.builder().attempt(attempt).question(question).build();
            ans = answerRepo.save(ans);

            // Link selected options
            if (item.getSelectedOptionIds() != null) {
                for (Long optId : item.getSelectedOptionIds()) {
                    var opt = optionRepo.findById(optId).orElseThrow(() -> new EntityNotFoundException("option"));
                    if (!opt.getQuestion().getId().equals(question.getId())) {
                        throw new SecurityException("Option not in this question");
                    }
                    ans.getSelectedOptions().add(opt);
                }
            }
            persisted.put(question.getId(), ans);
        }

        // Score objective questions
        int score = 0;
        int total = 0;
        var questions = questionRepo.findByQuizIdOrderByPositionAsc(attempt.getQuiz().getId());
        for (var q : questions) {
            total += Optional.ofNullable(q.getMarks()).orElse(1);
            var correctOpts = optionRepo.findByQuestionIdOrderByPositionAsc(q.getId())
                    .stream().filter(QuestionOption::isCorrect).map(QuestionOption::getId).toList();
            var ans = persisted.get(q.getId());
            var selected = ans == null ? List.<Long>of() :
                    ans.getSelectedOptions().stream().map(QuestionOption::getId).toList();

            if (q.getType() == Question.Type.SINGLE_CHOICE) {
                if (selected.size() == 1 && correctOpts.size() == 1 && selected.get(0).equals(correctOpts.get(0))) {
                    score += Optional.ofNullable(q.getMarks()).orElse(1);
                }
            } else if (q.getType() == Question.Type.MULTIPLE_CHOICE) {
                // Full marks only if exact set match (no partials)
                var s = new java.util.HashSet<>(selected);
                var c = new java.util.HashSet<>(correctOpts);
                if (s.equals(c)) {
                    score += Optional.ofNullable(q.getMarks()).orElse(1);
                }
            }
        }

        attempt.setScore(score);
        attempt.setStatus(Attempt.Status.SUBMITTED);
        attempt.setSubmittedAt(java.time.LocalDateTime.now());
        attemptRepo.save(attempt);

        return SubmitAttemptResponse.builder()
                .attemptId(attempt.getId())
                .status(attempt.getStatus().name())
                .score(score)
                .totalMarks(total)
                .build();
    }

    @Transactional(readOnly = true)
    public AttemptDetailDTO getAttempt(String requesterEmail, Long attemptId) {
        var attempt = attemptRepo.findById(attemptId).orElseThrow(() -> new EntityNotFoundException("attempt"));
        var meIsOwner = attempt.getUser().getEmail().equals(requesterEmail);
        if (!meIsOwner) {
            // only teacher/admin can view others' attempts
            var me = userRepo.findByEmail(requesterEmail).orElseThrow();
            if (me.getRole() == Role.STUDENT) throw new SecurityException("Forbidden");
        }
        var answers = attempt.getAnswers();
        List<AttemptDetailDTO.AnswerView> views = answers.stream().map(a ->
                AttemptDetailDTO.AnswerView.builder()
                        .questionId(a.getQuestion().getId())
                        .selectedOptionIds(a.getSelectedOptions().stream().map(QuestionOption::getId).toList())
                        .build()
        ).toList();
        int total = questionRepo.findByQuizIdOrderByPositionAsc(attempt.getQuiz().getId())
                .stream().map(q -> Optional.ofNullable(q.getMarks()).orElse(1)).reduce(0, Integer::sum);
        return AttemptDetailDTO.builder()
                .attemptId(attempt.getId())
                .quizId(attempt.getQuiz().getId())
                .status(attempt.getStatus().name())
                .score(attempt.getScore())
                .totalMarks(total)
                .answers(views)
                .build();
    }
}
