// src/main/java/com/quizplatform/quiz/service/QuizService.java
package com.quizplatform.quiz.service;

import com.quizplatform.quiz.dto.*;
import com.quizplatform.quiz.dto.quizzes.*;
import com.quizplatform.quiz.entity.*;
import com.quizplatform.quiz.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class QuizService {

    private final QuizRepository quizRepo;
    private final CategoryRepository categoryRepo;
    private final UserRepository userRepo;
    private final QuestionRepository questionRepo;
    private final QuestionOptionRepository optionRepo;

    public QuizService(QuizRepository quizRepo, CategoryRepository categoryRepo, UserRepository userRepo,
                       QuestionRepository questionRepo, QuestionOptionRepository optionRepo) {
        this.quizRepo = quizRepo;
        this.categoryRepo = categoryRepo;
        this.userRepo = userRepo;
        this.questionRepo = questionRepo;
        this.optionRepo = optionRepo;
    }

    @Transactional
    public Long createQuiz(String creatorEmail, CreateQuizRequest req) {
        var creator = userRepo.findByEmail(creatorEmail).orElseThrow(() -> new EntityNotFoundException("creator not found"));
        if (creator.getRole() == Role.STUDENT) throw new SecurityException("Not allowed");

        var category = categoryRepo.findById(req.getCategoryId()).orElseThrow(() -> new EntityNotFoundException("category"));

        var quiz = Quiz.builder()
                .title(req.getTitle())
                .description(req.getDescription())
                .category(category)
                .createdBy(creator)
                .published(false)
                .durationMinutes(req.getDurationMinutes())
                .totalMarks(req.getTotalMarks())
                .build();

        int qpos = 1;
        for (var qReq : Optional.ofNullable(req.getQuestions()).orElse(List.of())) {
            var q = Question.builder()
                    .quiz(quiz)
                    .text(qReq.getText())
                    .type(Question.Type.valueOf(qReq.getType()))
                    .marks(qReq.getMarks() == null ? 1 : qReq.getMarks())
                    .position(qReq.getPosition() == null ? qpos : qReq.getPosition())
                    .build();
            int opos = 1;
            for (var oReq : Optional.ofNullable(qReq.getOptions()).orElse(List.of())) {
                var opt = QuestionOption.builder()
                        .question(q)
                        .text(oReq.getText())
                        .correct(oReq.isCorrect())
                        .position(oReq.getPosition() == null ? opos : oReq.getPosition())
                        .build();
                q.addOption(opt);
                opos++;
            }
            quiz.addQuestion(q);
            qpos++;
        }

        quiz = quizRepo.save(quiz);
        return quiz.getId();
    }

    @Transactional(readOnly = true)
    public QuizDetailDTO getQuizDetail(Long id) {
        var quiz = quizRepo.findById(id).orElseThrow(() -> new EntityNotFoundException("quiz"));
        var questions = questionRepo.findByQuizIdOrderByPositionAsc(id);
        List<QuestionDTO> qdtos = new ArrayList<>();
        for (var q : questions) {
            var options = optionRepo.findByQuestionIdOrderByPositionAsc(q.getId());
            var odtos = options.stream().map(o -> OptionDTO.builder()
                    .id(o.getId()).text(o.getText()).position(o.getPosition()).build()).toList();
            qdtos.add(QuestionDTO.builder()
                    .id(q.getId()).text(q.getText()).type(q.getType().name())
                    .marks(q.getMarks()).position(q.getPosition()).options(odtos).build());
        }
        return QuizDetailDTO.builder()
                .id(quiz.getId())
                .title(quiz.getTitle())
                .description(quiz.getDescription())
                .categoryId(quiz.getCategory().getId())
                .categoryName(quiz.getCategory().getName())
                .published(quiz.isPublished())
                .durationMinutes(quiz.getDurationMinutes())
                .totalMarks(quiz.getTotalMarks())
                .questions(qdtos)
                .build();
    }

    @Transactional(readOnly = true)
    public List<QuizSummaryDTO> listPublishedByCategory(Long categoryId) {
        var list = categoryId == null ? quizRepo.findByPublishedTrue()
                : quizRepo.findByCategoryId(categoryId).stream().filter(Quiz::isPublished).toList();

        List<QuizSummaryDTO> res = new ArrayList<>();
        for (var q : list) {
            res.add(QuizSummaryDTO.builder()
                    .id(q.getId()).title(q.getTitle()).description(q.getDescription())
                    .categoryId(q.getCategory().getId()).categoryName(q.getCategory().getName())
                    .createdByEmail(q.getCreatedBy().getEmail()).published(q.isPublished())
                    .build());
        }
        return res;
    }

    @Transactional
    public void updateQuizMeta(Long id, UpdateQuizRequest req, String editorEmail) {
        var editor = userRepo.findByEmail(editorEmail).orElseThrow(() -> new EntityNotFoundException("editor"));
        if (editor.getRole() == Role.STUDENT) throw new SecurityException("Not allowed");

        var quiz = quizRepo.findById(id).orElseThrow(() -> new EntityNotFoundException("quiz"));
        if (req.getTitle() != null) quiz.setTitle(req.getTitle());
        if (req.getDescription() != null) quiz.setDescription(req.getDescription());
        if (req.getDurationMinutes() != null) quiz.setDurationMinutes(req.getDurationMinutes());
        if (req.getTotalMarks() != null) quiz.setTotalMarks(req.getTotalMarks());
        if (req.getPublished() != null) quiz.setPublished(req.getPublished());
        quizRepo.save(quiz);
    }

    @Transactional
    public void deleteQuiz(Long id, String deleterEmail) {
        var deleter = userRepo.findByEmail(deleterEmail).orElseThrow(() -> new EntityNotFoundException("deleter"));
        if (deleter.getRole() != Role.ADMIN) throw new SecurityException("Admin only");
        quizRepo.deleteById(id);
    }
}
