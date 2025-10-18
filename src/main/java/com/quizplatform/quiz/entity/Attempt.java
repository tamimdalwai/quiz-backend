// src/main/java/com/quizplatform/quiz/entity/Attempt.java
package com.quizplatform.quiz.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
        name = "attempts",
        uniqueConstraints = {
                // Optional: prevent multiple simultaneous in-progress attempts if desired
                // @UniqueConstraint(columnNames = {"quiz_id","user_id","status"})
        },
        indexes = {
                @Index(name = "idx_attempt_quiz", columnList = "quiz_id"),
                @Index(name = "idx_attempt_user", columnList = "user_id")
        }
)
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
@EntityListeners(AuditingEntityListener.class)
public class Attempt {

    public enum Status { IN_PROGRESS, SUBMITTED, GRADED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Status status;

    private Integer score; // filled on submit/grade

    @CreatedDate
    @Column(name = "started_at", updatable = false)
    private LocalDateTime startedAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    private LocalDateTime submittedAt;

    @OneToMany(
            mappedBy = "attempt",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @Builder.Default
    private Set<AttemptAnswer> answers = new HashSet<>();

    public void addAnswer(AttemptAnswer a) {
        a.setAttempt(this);
        this.answers.add(a);
    }
}
