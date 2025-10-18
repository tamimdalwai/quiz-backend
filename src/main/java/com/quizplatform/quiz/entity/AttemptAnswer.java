// src/main/java/com/quizplatform/quiz/entity/AttemptAnswer.java
package com.quizplatform.quiz.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
        name = "attempt_answers",
        indexes = {
                @Index(name = "idx_ans_attempt", columnList = "attempt_id"),
                @Index(name = "idx_ans_question", columnList = "question_id")
        }
)
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class AttemptAnswer {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id", nullable = false)
    private Attempt attempt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    // Selected options for the question (supports multi-select)
    @ManyToMany
    @JoinTable(
            name = "attempt_answer_options",
            joinColumns = @JoinColumn(name = "attempt_answer_id"),
            inverseJoinColumns = @JoinColumn(name = "option_id")
    )
    @Builder.Default
    private Set<QuestionOption> selectedOptions = new HashSet<>();
}
