package com.quizplatform.quiz.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaderboardDTO {
    private int rank;
    private String name;
    private Integer score;
    private String quizName;
    private String subject; // category name
    private LocalDateTime submittedAt;
}
