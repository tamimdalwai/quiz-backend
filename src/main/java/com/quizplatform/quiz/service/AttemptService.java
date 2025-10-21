package com.quizplatform.quiz.service;

import com.quizplatform.quiz.dto.Role;
import com.quizplatform.quiz.dto.attempt.*;
import com.quizplatform.quiz.entity.*;
import com.quizplatform.quiz.repository.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * AttemptService
 *
 * Handles quiz attempt lifecycle:
 * - Start
 * - Submit
 * - View details
 * - List attempts
 * - Delete attempts
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AttemptService {

    private final AttemptRepository attemptRepo;
    private final AttemptAnswerRepository answerRepo;
    private final QuizRepository quizRepo;
    private final QuestionRepository questionRepo;
    private final QuestionOptionRepository optionRepo;
    private final UserRepository userRepo;

    // ───────────────────────────── START ATTEMPT ───────────────────────────── //

    @Transactional
    public StartAttemptResponse startAttempt(String studentEmail, Long quizId) {
        var user = userRepo.findByEmail(studentEmail)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + studentEmail));
        enforceRole(user, Role.STUDENT);

        var quiz = quizRepo.findById(quizId)
                .orElseThrow(() -> new EntityNotFoundException("Quiz not found: " + quizId));
        if (!quiz.isPublished()) throw new IllegalStateException("Quiz not published");

        var existingAttempt = attemptRepo.findByQuizIdAndUserId(quizId, user.getId())
                .stream()
                .filter(a -> a.getStatus() == Status.IN_PROGRESS)
                .findFirst();

        if (existingAttempt.isPresent()) {
            var a = existingAttempt.get();
            log.info("Returning existing in-progress attempt: attemptId={} for user={}", a.getId(), studentEmail);
            return StartAttemptResponse.builder()
                    .attemptId(a.getId())
                    .quizId(quizId)
                    .status(a.getStatus().name())
                    .build();
        }

        var attempt = Attempt.builder()
                .quiz(quiz)
                .user(user)
                .status(Status.IN_PROGRESS)
                .score(null)
                .build();
        attempt = attemptRepo.save(attempt);

        log.info("New attempt started: attemptId={} quizId={} user={}", attempt.getId(), quizId, studentEmail);

        return StartAttemptResponse.builder()
                .attemptId(attempt.getId())
                .quizId(quizId)
                .status(attempt.getStatus().name())
                .build();
    }

    // ───────────────────────────── SUBMIT ATTEMPT ───────────────────────────── //

    @Transactional
    public SubmitAttemptResponse submitAttempt(String studentEmail, Long attemptId, SubmitAttemptRequest req) {
        var attempt = attemptRepo.findById(attemptId)
                .orElseThrow(() -> new EntityNotFoundException("Attempt not found: " + attemptId));
        if (!attempt.getUser().getEmail().equals(studentEmail))
            throw new SecurityException("Attempt does not belong to user: " + studentEmail);
        if (attempt.getStatus() != Status.IN_PROGRESS)
            throw new IllegalStateException("Attempt not in progress: " + attemptId);

        // Clear previous answers
        answerRepo.findByAttemptId(attemptId).forEach(answerRepo::delete);

        // Persist answers
        Map<Long, AttemptAnswer> persistedAnswers = persistAnswers(req.getAnswers(), attempt);

        // Compute score
        int totalMarks = 0;
        int score = calculateScore(attempt, persistedAnswers);
        totalMarks = getTotalMarks(attempt.getQuiz().getId());

        // Update attempt
        attempt.setScore(score);
        attempt.setStatus(Status.SUBMITTED);
        attempt.setSubmittedAt(LocalDateTime.now());
        attemptRepo.save(attempt);

        log.info("Attempt submitted: attemptId={} user={} score={}/{}", attemptId, studentEmail, score, totalMarks);

        return SubmitAttemptResponse.builder()
                .attemptId(attemptId)
                .status(attempt.getStatus().name())
                .score(score)
                .totalMarks(totalMarks)
                .build();
    }

    // ───────────────────────────── GET ATTEMPT DETAILS ───────────────────────────── //

    @Transactional(readOnly = true)
    public AttemptDetailDTO getAttempt(String requesterEmail, Long attemptId) {
        var attempt = attemptRepo.findById(attemptId)
                .orElseThrow(() -> new EntityNotFoundException("Attempt not found: " + attemptId));
        var requester = userRepo.findByEmail(requesterEmail)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + requesterEmail));

        boolean isOwner = attempt.getUser().getEmail().equals(requesterEmail);
        if (!isOwner && requester.getRole() == Role.STUDENT) {
            throw new SecurityException("Forbidden: Students cannot access others' attempts");
        }

        List<AttemptDetailDTO.AnswerView> answers = attempt.getAnswers().stream()
                .map(a -> AttemptDetailDTO.AnswerView.builder()
                        .questionId(a.getQuestion().getId())
                        .selectedOptionIds(a.getSelectedOptions().stream().map(QuestionOption::getId).toList())
                        .build())
                .toList();

        int totalMarks = getTotalMarks(attempt.getQuiz().getId());

        return AttemptDetailDTO.builder()
                .attemptId(attempt.getId())
                .quizId(attempt.getQuiz().getId())
                .status(attempt.getStatus().name())
                .score(attempt.getScore())
                .totalMarks(totalMarks)
                .answers(answers)
                .build();
    }

    // ───────────────────────────── LIST ATTEMPTS ───────────────────────────── //

    public List<AttemptRow> listAttempts(Long quizId, Long userId, String status) {
        return attemptRepo.findAll().stream()
                .filter(a -> quizId == null || a.getQuiz().getId().equals(quizId))
                .filter(a -> userId == null || a.getUser().getId().equals(userId))
                .filter(a -> status == null || a.getStatus().name().equalsIgnoreCase(status))
                .map(a -> new AttemptRow(
                        a.getId(),
                        a.getQuiz().getId(),
                        a.getQuiz().getTitle(),
                        a.getUser().getId(),
                        a.getUser().getName(),
                        a.getStatus().name(),
                        a.getScore(),
                        a.getStartedAt(),
                        a.getSubmittedAt()
                ))
                .toList();
    }

    // ───────────────────────────── DELETE ATTEMPT ───────────────────────────── //

    @Transactional
    public void deleteAttempt(Long id) {
        var attempt = attemptRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Attempt not found: " + id));
        attemptRepo.delete(attempt);
        log.info("Deleted attempt id={}", id);
    }

    // ───────────────────────────── PRIVATE HELPERS ───────────────────────────── //

    private void enforceRole(User user, Role required) {
        if (user.getRole() != required) {
            throw new SecurityException("User " + user.getEmail() + " does not have required role: " + required);
        }
    }

    private Map<Long, AttemptAnswer> persistAnswers(List<SubmitAnswerItem> answers, Attempt attempt) {
        Map<Long, AttemptAnswer> persisted = new HashMap<>();

        for (var item : Optional.ofNullable(answers).orElse(List.of())) {
            var question = questionRepo.findById(item.getQuestionId())
                    .orElseThrow(() -> new EntityNotFoundException("Question not found: " + item.getQuestionId()));
            if (!question.getQuiz().getId().equals(attempt.getQuiz().getId()))
                throw new SecurityException("Question " + item.getQuestionId() + " does not belong to quiz");

            var ans = AttemptAnswer.builder().attempt(attempt).question(question).build();
            ans = answerRepo.save(ans);

            if (item.getSelectedOptionIds() != null) {
                for (Long optId : item.getSelectedOptionIds()) {
                    var opt = optionRepo.findById(optId)
                            .orElseThrow(() -> new EntityNotFoundException("Option not found: " + optId));
                    if (!opt.getQuestion().getId().equals(question.getId()))
                        throw new SecurityException("Option " + optId + " does not belong to question " + question.getId());
                    ans.getSelectedOptions().add(opt);
                }
            }

            persisted.put(question.getId(), ans);
        }

        return persisted;
    }

    private int calculateScore(Attempt attempt, Map<Long, AttemptAnswer> persisted) {
        int score = 0;

        var questions = questionRepo.findByQuizIdOrderByPositionAsc(attempt.getQuiz().getId());
        for (var q : questions) {
            int marks = Optional.ofNullable(q.getMarks()).orElse(1);
            var correctOpts = optionRepo.findByQuestionIdOrderByPositionAsc(q.getId())
                    .stream().filter(QuestionOption::isCorrect)
                    .map(QuestionOption::getId)
                    .toList();

            var ans = persisted.get(q.getId());
            var selected = ans == null ? List.<Long>of() : ans.getSelectedOptions().stream().map(QuestionOption::getId).toList();

            if (q.getType() == Question.Type.SINGLE_CHOICE) {
                if (selected.size() == 1 && correctOpts.size() == 1 && selected.get(0).equals(correctOpts.get(0))) {
                    score += marks;
                }
            } else if (q.getType() == Question.Type.MULTIPLE_CHOICE) {
                if (new HashSet<>(selected).equals(new HashSet<>(correctOpts))) {
                    score += marks;
                }
            }
        }

        return score;
    }

    private int getTotalMarks(Long quizId) {
        return questionRepo.findByQuizIdOrderByPositionAsc(quizId).stream()
                .map(q -> Optional.ofNullable(q.getMarks()).orElse(1))
                .reduce(0, Integer::sum);
    }
}
