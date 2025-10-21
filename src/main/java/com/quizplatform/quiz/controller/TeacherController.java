// src/main/java/com/quizplatform/quiz/controller/TeacherController.java
package com.quizplatform.quiz.controller;

import com.quizplatform.quiz.dto.DeptCount;
import com.quizplatform.quiz.dto.quizzes.QuizSummaryDTO;
import com.quizplatform.quiz.dto.teacher.StudentScoreDTO;
import com.quizplatform.quiz.dto.teacher.TeacherProfileDTO;
import com.quizplatform.quiz.service.TeacherService;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/teacher")
@PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService teacherService;

    // 1) Total students by department (all departments)
    @GetMapping("/metrics/departments")
    public ResponseEntity<List<DeptCount>> totalStudentsByDepartment(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(teacherService.totalStudentsByDepartment(userDetails));
    }

    // 2) Average score for the current teacher's department (consider submitted attempts only)
    @GetMapping("/metrics/department/avg-score")
    public ResponseEntity<BigDecimal> averageScoreForMyDepartment(@AuthenticationPrincipal UserDetails me) {
        return ResponseEntity.ok(teacherService.averageScoreForDepartmentOf(me.getUsername()));
    }

    // 3) List quizzes created by the current teacher
    @GetMapping("/quizzes")
    public ResponseEntity<List<QuizSummaryDTO>> myQuizzes(@AuthenticationPrincipal UserDetails me) {
        return ResponseEntity.ok(teacherService.listMyQuizzes(me.getUsername()));
    }

    @GetMapping("/profile")
    public ResponseEntity<TeacherProfileDTO> myProfile(@AuthenticationPrincipal UserDetails me) {
        return ResponseEntity.ok(teacherService.getTeacherProfile(me.getUsername()));
    }

    @GetMapping("/students")
    public ResponseEntity<List<StudentScoreDTO>> myStudents(
            @AuthenticationPrincipal UserDetails me,
            @RequestParam(name = "order", required = false, defaultValue = "desc") String order
    ) {
        return ResponseEntity.ok(teacherService.listMyStudentsWithScores(me.getUsername(), order));
    }

}
