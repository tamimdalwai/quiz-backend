package com.quizplatform.quiz.service;

import com.quizplatform.quiz.dto.*;
import com.quizplatform.quiz.dto.quizzes.*;
import com.quizplatform.quiz.entity.*;
import com.quizplatform.quiz.repository.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * QuizService
 *
 * Provides CRUD operations and management for quizzes:
 * - Create quizzes with questions and options
 * - List quizzes by creator or for students
 * - Retrieve detailed quiz information
 * - Update metadata and manage publish status
 * - Delete quizzes with cascading cleanup
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class QuizService {

    private final QuizRepository quizRepo;
    private final CategoryRepository categoryRepo;
    private final UserRepository userRepo;
    private final QuestionRepository questionRepo;
    private final QuestionOptionRepository optionRepo;
    private final AttemptAnswerRepository attemptAnswerRepo;
    private final AttemptRepository attemptRepo;

    // ───────────────────────────── CREATE QUIZ ───────────────────────────── //
    @Transactional
    public Long createQuiz(String creatorEmail, CreateQuizRequest req) {
        log.info("Starting quiz creation by: {}", creatorEmail);

        var creator = userRepo.findByEmail(creatorEmail)
                .orElseThrow(() -> new EntityNotFoundException("Creator not found: " + creatorEmail));
        validateCreatorRole(creator);

        var category = categoryRepo.findById(req.getCategoryId())
                .orElseThrow(() -> new EntityNotFoundException("Category not found: " + req.getCategoryId()));

        var quiz = Quiz.builder()
                .title(req.getTitle())
                .description(req.getDescription())
                .category(category)
                .createdBy(creator)
                .published(false)
                .durationMinutes(req.getDurationMinutes())
                .totalMarks(req.getTotalMarks())
                .build();

        addQuestionsToQuiz(quiz, req.getQuestions());
        quiz = quizRepo.save(quiz);

        log.info("Quiz created successfully: id={}, title={}", quiz.getId(), quiz.getTitle());
        return quiz.getId();
    }

    private void validateCreatorRole(User creator) {
        if (creator.getRole() == Role.STUDENT) {
            log.warn("Unauthorized quiz creation attempt by STUDENT: {}", creator.getEmail());
            throw new SecurityException("STUDENT role cannot create quizzes");
        }
    }

    private void addQuestionsToQuiz(Quiz quiz, List<CreateQuestionRequest> questions) {
        if (questions == null) return;

        int qPos = 1;
        for (var qReq : questions) {
            var question = Question.builder()
                    .quiz(quiz)
                    .text(qReq.getText())
                    .type(Question.Type.valueOf(qReq.getType()))
                    .marks(Optional.ofNullable(qReq.getMarks()).orElse(1))
                    .position(Optional.ofNullable(qReq.getPosition()).orElse(qPos))
                    .build();

            addOptionsToQuestion(question, qReq.getOptions());
            quiz.addQuestion(question);
            qPos++;
        }
    }

    private void addOptionsToQuestion(Question question, List<CreateOptionRequest> options) {
        if (options == null) return;

        int oPos = 1;
        for (var oReq : options) {
            var option = QuestionOption.builder()
                    .question(question)
                    .text(oReq.getText())
                    .correct(oReq.isCorrect())
                    .position(Optional.ofNullable(oReq.getPosition()).orElse(oPos))
                    .build();
            question.addOption(option);
            oPos++;
        }
    }

    // ───────────────────────────── LIST QUIZZES ───────────────────────────── //
    @Transactional(readOnly = true)
    public List<QuizSummaryDTO> listMyQuizzes(String creatorEmail) {
        log.debug("Fetching quizzes for creator: {}", creatorEmail);
        var creator = userRepo.findByEmail(creatorEmail)
                .orElseThrow(() -> new EntityNotFoundException("Creator not found: " + creatorEmail));
        return quizRepo.findByCreatedBy(creator).stream().map(this::buildSummary).toList();
    }

    @Transactional(readOnly = true)
    public List<QuizSummaryDTO> listPublishedForStudent(String studentEmail) {
        log.debug("Fetching published quizzes for student={}", studentEmail);

        var student = userRepo.findByEmail(studentEmail)
                .orElseThrow(() -> new EntityNotFoundException("Student not found: " + studentEmail));

        if (student.getRole() != Role.STUDENT) {
            throw new SecurityException("Only students can view department quizzes");
        }

        String studentDepartment = student.getDepartment();
        String studentClass = student.getStudentClass();

        log.info("Fetching quizzes for department='{}', class='{}'", studentDepartment, studentClass);

        var quizzes = quizRepo.findPublishedForDepartment(studentDepartment);
        return quizzes.stream().map(this::buildSummary).toList();
    }

    @Transactional(readOnly = true)
    public List<QuizSummaryDTO> listAllQuizzesForAdmin() {
        log.debug("Fetching all quizzes for admin overview");
        return quizRepo.findAll().stream().map(this::buildSummary).toList();
    }

    @Transactional(readOnly = true)
    public QuizDetailDTO getQuizDetail(Long id) {
        log.debug("Retrieving quiz details: id={}", id);

        var quiz = quizRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Quiz not found: " + id));

        var questionDTOs = questionRepo.findByQuizIdOrderByPositionAsc(id).stream().map(q -> {
            var optionDTOs = optionRepo.findByQuestionIdOrderByPositionAsc(q.getId()).stream()
                    .map(o -> OptionDTO.builder()
                            .id(o.getId())
                            .text(o.getText())
                            .position(o.getPosition())
                            .correct(o.isCorrect()) // Include correct flag for teachers
                            .build())
                    .toList();

            // Collect correct answer positions
            List<Integer> correctAnswerPositions = optionDTOs.stream()
                    .filter(OptionDTO::getCorrect)
                    .map(OptionDTO::getPosition)
                    .sorted()
                    .toList();

            return QuestionDTO.builder()
                    .id(q.getId())
                    .text(q.getText())
                    .type(q.getType().name())
                    .marks(q.getMarks())
                    .position(q.getPosition())
                    .options(optionDTOs)
                    .correctAnswerPositions(correctAnswerPositions)
                    .build();
        }).toList();

        int currentTotalMarks = questionDTOs.stream()
                .mapToInt(q -> Optional.ofNullable(q.getMarks()).orElse(0))
                .sum();

        // Ensure totalMarks >= currentTotalMarks
        int totalMarksAdjusted = Math.max(Optional.ofNullable(quiz.getTotalMarks()).orElse(0), currentTotalMarks);

        return QuizDetailDTO.builder()
                .id(quiz.getId())
                .title(quiz.getTitle())
                .description(quiz.getDescription())
                .categoryId(quiz.getCategory().getId())
                .categoryName(quiz.getCategory().getName())
                .published(quiz.isPublished())
                .durationMinutes(quiz.getDurationMinutes())
                .totalMarks(totalMarksAdjusted)
                .currentTotalMarks(currentTotalMarks)
                .questions(questionDTOs)
                .build();
    }



    // ───────────────────────────── UPDATE QUIZ METADATA ───────────────────────────── //
    @Transactional
    public void updateQuizMeta(Long id, UpdateQuizRequest req, String editorEmail) {
        log.info("Updating quiz meta id={} by editor={}", id, editorEmail);

        var editor = userRepo.findByEmail(editorEmail)
                .orElseThrow(() -> new EntityNotFoundException("Editor not found: " + editorEmail));

        if (editor.getRole() == Role.STUDENT)
            throw new SecurityException("STUDENT role cannot update quizzes");

        var quiz = quizRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Quiz not found: " + id));

        if (editor.getRole() == Role.TEACHER && !quiz.getCreatedBy().getId().equals(editor.getId())) {
            throw new SecurityException("Teachers can only update their own quizzes");
        }

        // Update metadata fields
        if (req.getTitle() != null) quiz.setTitle(req.getTitle());
        if (req.getDescription() != null) quiz.setDescription(req.getDescription());
        if (req.getDurationMinutes() != null) quiz.setDurationMinutes(req.getDurationMinutes());

        // Calculate current total marks from questions
        int currentTotalMarks = questionRepo.findByQuizIdOrderByPositionAsc(id).stream()
                .mapToInt(q -> Optional.ofNullable(q.getMarks()).orElse(0))
                .sum();

        Integer existingTotalMarks = quiz.getTotalMarks();
        Integer requestedTotalMarks = req.getTotalMarks();

        int newTotalMarks = existingTotalMarks;

        if (requestedTotalMarks != null) {
            newTotalMarks = requestedTotalMarks;
            log.debug("Manual totalMarks update requested: {}", requestedTotalMarks);
        }

        if (currentTotalMarks > newTotalMarks) {
            log.info("Auto-adjusting totalMarks (current={} > existing={})", currentTotalMarks, newTotalMarks);
            newTotalMarks = currentTotalMarks;
        }

        quiz.setTotalMarks(newTotalMarks);
        quizRepo.save(quiz);

        log.info("✅ Quiz meta updated successfully: id={}, totalMarks={}, currentTotalMarks={}",
                id, newTotalMarks, currentTotalMarks);
    }

    // ───────────────────────────── DELETE QUIZ ───────────────────────────── //
    @Transactional
    public void deleteQuiz(Long quizId, String deleterEmail) {
        log.info("Deleting quiz id={} by deleter={}", quizId, deleterEmail);

        var deleter = userRepo.findByEmail(deleterEmail)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + deleterEmail));

        if (deleter.getRole() != Role.ADMIN && deleter.getRole() != Role.TEACHER) {
            throw new SecurityException("Only ADMIN or TEACHER can delete quizzes");
        }

        attemptAnswerRepo.deleteJoinByQuizId(quizId);
        attemptAnswerRepo.deleteAnswersByQuizId(quizId);
        attemptRepo.deleteByQuizId(quizId);
        quizRepo.deleteById(quizId);

        log.info("Quiz and related entities deleted successfully: id={}", quizId);
    }

    // ───────────────────────────── PUBLISH/UNPUBLISH QUIZ ───────────────────────────── //
    @Transactional
    public void adminSetPublish(Long id, boolean published, String adminEmail) {
        log.info("Admin {} setting publish={} for quizId={}", adminEmail, published, id);

        var admin = userRepo.findByEmail(adminEmail)
                .orElseThrow(() -> new EntityNotFoundException("Admin not found: " + adminEmail));

        if (admin.getRole() != Role.ADMIN && admin.getRole()  != Role.TEACHER) {
            throw new SecurityException("Only ADMIN can toggle publish status");
        }

        var quiz = quizRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Quiz not found: " + id));

        quiz.setPublished(published);
        quizRepo.save(quiz);

        log.info("Quiz publish status updated: id={}, published={}", id, published);
    }

    // ───────────────────────────── Update Quiz Questions  ───────────────────────────── //
    @Transactional
    public void updateQuizQuestions(Long quizId, UpdateQuizQuestionsRequest req, String editorEmail) {
        User editor = userRepo.findByEmail(editorEmail)
                .orElseThrow(() -> new EntityNotFoundException("Editor not found: " + editorEmail));

        if (editor.getRole() == Role.STUDENT) {
            throw new SecurityException("STUDENT role cannot update quizzes");
        }

        Quiz quiz = quizRepo.findById(quizId)
                .orElseThrow(() -> new EntityNotFoundException("Quiz not found: " + quizId));

        if (editor.getRole() == Role.TEACHER && !quiz.getCreatedBy().getId().equals(editor.getId())) {
            throw new SecurityException("Teachers can only update their own quizzes");
        }

        deleteQuizQuestionsCascade(quizId);

        int qPos = 1;
        for (var qReq : req.getQuestions()) {
            Question question = Question.builder()
                    .quiz(quiz)
                    .text(qReq.getText())
                    .type(Question.Type.valueOf(qReq.getType()))
                    .marks(qReq.getMarks())
                    .position(qReq.getPosition() != null ? qReq.getPosition() : qPos)
                    .build();

            int oPos = 1;
            for (var oReq : qReq.getOptions()) {
                QuestionOption option = QuestionOption.builder()
                        .question(question)
                        .text(oReq.getText())
                        .correct(oReq.getCorrect())
                        .position(oReq.getPosition() != null ? oReq.getPosition() : oPos)
                        .build();
                question.addOption(option);
                oPos++;
            }
            quiz.addQuestion(question);
            qPos++;
        }

        quizRepo.save(quiz);
    }

    @Transactional
    public void deleteQuizQuestionsCascade(Long quizId) {
        attemptAnswerRepo.deleteJoinByQuizId(quizId);
        attemptAnswerRepo.deleteAnswersByQuizId(quizId);
        attemptRepo.deleteByQuizId(quizId);

        Quiz quiz = quizRepo.findById(quizId)
                .orElseThrow(() -> new EntityNotFoundException("Quiz not found: " + quizId));

        quiz.getQuestions().clear();
        quizRepo.save(quiz);
    }

    // ───────────────────────────── UTILITY ───────────────────────────── //
    private QuizSummaryDTO buildSummary(Quiz q) {
        return QuizSummaryDTO.builder()
                .id(q.getId())
                .title(q.getTitle())
                .description(q.getDescription())
                .categoryId(q.getCategory().getId())
                .categoryName(q.getCategory().getName())
                .createdByEmail(q.getCreatedBy().getEmail())
                .published(q.isPublished())
                .durationMinutes(q.getDurationMinutes())
                .totalMarks(q.getTotalMarks())
                .build();
    }
}
