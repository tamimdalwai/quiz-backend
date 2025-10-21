// src/main/java/com/quizplatform/quiz/entity/QuestionOption.java
package com.quizplatform.quiz.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "question_options",
        indexes = { @Index(name = "idx_opt_question", columnList = "question_id") }
)
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class QuestionOption {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @NotBlank
    @Column(nullable = false, length = 500)
    private String text;

    // For objective questions, store correctness here
    @Builder.Default
    @Column(nullable = false)
    private boolean correct = false;

    // Optional: option ordering
    @Builder.Default
    @Column(nullable = false)
    private Integer position = 0;

    @OneToMany(
            mappedBy = "selectedOptions",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<AttemptAnswer> attemptAnswers = new ArrayList<>();
}
