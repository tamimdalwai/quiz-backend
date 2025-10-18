// src/main/java/com/quizplatform/quiz/entity/Question.java
package com.quizplatform.quiz.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "questions",
        indexes = {
                @Index(name = "idx_question_quiz", columnList = "quiz_id")
        }
)
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class Question {

    public enum Type { SINGLE_CHOICE, MULTIPLE_CHOICE }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;

    @NotBlank
    @Column(nullable = false, length = 1000)
    private String text;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Type type;

    // Optional: marks and ordering
    @Builder.Default
    @Column(nullable = false)
    private Integer marks = 1;

    @Builder.Default
    @Column(nullable = false)
    private Integer position = 0;

    @OneToMany(
            mappedBy = "question",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("position ASC")
    @Builder.Default
    private List<QuestionOption> options = new ArrayList<>();

    public void addOption(QuestionOption opt) {
        opt.setQuestion(this);
        this.options.add(opt);
    }
}
