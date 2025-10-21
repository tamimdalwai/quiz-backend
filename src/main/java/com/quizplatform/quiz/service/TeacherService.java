// src/main/java/com/quizplatform/quiz/service/TeacherService.java
package com.quizplatform.quiz.service;

import com.quizplatform.quiz.dto.DeptCount;
import com.quizplatform.quiz.dto.Role;
import com.quizplatform.quiz.dto.attempt.Status;
import com.quizplatform.quiz.dto.quizzes.QuizSummaryDTO;
import com.quizplatform.quiz.dto.teacher.StudentScoreDTO;
import com.quizplatform.quiz.dto.teacher.TeacherProfileDTO;
import com.quizplatform.quiz.entity.Attempt;
import com.quizplatform.quiz.entity.User;
import com.quizplatform.quiz.repository.AttemptRepository;
import com.quizplatform.quiz.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeacherService {

    private final UserRepository userRepo;
    private final AttemptRepository attemptRepo;
    private final QuizService quizService;

    // 1) Total students by department (across all departments)
    public List<DeptCount> totalStudentsByDepartment(UserDetails userDetails) {
        var teacher = userRepo.findByEmail(userDetails.getUsername());
        var all = userRepo.findAll();
        Map<String, Long> grouped = all.stream()
                .filter(u -> u.getRole() == Role.STUDENT && teacher.get().getDepartment().equalsIgnoreCase(u.getDepartment()))
                .collect(Collectors.groupingBy(
                        // normalize missing department to "Unknown"
                        u -> Optional.ofNullable(u.getDepartment()).filter(s -> !s.isBlank()).orElse("Unknown"),
                        Collectors.counting()
                ));

        return grouped.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .map(e -> new DeptCount(e.getKey(), e.getValue()))
                .toList();
    }

    // 2) Average score for students in the teacher's department (submitted attempts only)
    public BigDecimal averageScoreForDepartmentOf(String teacherEmail) {
        User teacher = userRepo.findByEmail(teacherEmail)
                .orElseThrow(() -> new EntityNotFoundException("teacher"));
        //String dept = Optional.ofNullable(teacher.getDepartment()).orElse("");

        // Load all attempts and filter: student's department matches teacher's dept, status SUBMITTED, score != null
        var attempts = attemptRepo.findAll().stream()
                .filter(a -> a.getStatus() == Status.SUBMITTED)
                .filter(a -> a.getScore() != null)
                .filter(a -> teacher.getDepartment().equalsIgnoreCase(a.getUser().getDepartment()))
                .map(Attempt::getScore)
                .mapToInt(Integer::intValue)
                .toArray();

        if (attempts.length == 0) return BigDecimal.ZERO;
        double avg = Arrays.stream(attempts).average().orElse(0.0);
        return BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP);
    }

    // 3) Quizzes created by the current teacher (reuse existing QuizService)
    public List<QuizSummaryDTO> listMyQuizzes(String teacherEmail) {
        return quizService.listMyQuizzes(teacherEmail);
    }

    public TeacherProfileDTO getTeacherProfile(String teacherEmail) {
        User teacher = userRepo.findByEmail(teacherEmail).orElseThrow(() -> new EntityNotFoundException("teacher"));
        String dept = Optional.ofNullable(teacher.getDepartment()).orElse("");
        // Collect distinct classes of students in this department (assumes User has getStudentClass or getClazz or similar)
        var classes = userRepo.findAll().stream()
                .filter(u -> u.getRole() == Role.STUDENT)
                .filter(u -> dept.equals(Optional.ofNullable(u.getDepartment()).orElse("")))
                .map(u -> Optional.ofNullable(u.getStudentClass()).orElse("Unknown")) // adapt getter name if different
                .filter(s -> !s.isBlank())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        return new TeacherProfileDTO(dept, classes);
    }

    public List<StudentScoreDTO> listMyStudentsWithScores(String teacherEmail, String order) {
        User teacher = userRepo.findByEmail(teacherEmail)
                .orElseThrow(() -> new EntityNotFoundException("teacher"));
        String dept = Optional.ofNullable(teacher.getDepartment()).orElse("");

        // Get all students in teacher's department
        List<User> studentsInDept = userRepo.findAll().stream()
                .filter(u -> Role.STUDENT.equals(u.getRole()))
                .filter(u -> dept.equals(Optional.ofNullable(u.getDepartment()).orElse("")))
                .collect(Collectors.toList());

        // Get all attempts for those students (no filtering)
        List<Attempt> attempts = attemptRepo.findAll().stream()
                .filter(a -> dept.equals(Optional.ofNullable(a.getUser().getDepartment()).orElse("")))
                .collect(Collectors.toList());

        Map<User, List<Attempt>> attemptsByStudent = attempts.stream()
                .collect(Collectors.groupingBy(Attempt::getUser));

        // Build DTO list with avg scores, quiz names and statuses aggregated
        List<StudentScoreDTO> students = studentsInDept.stream()
                .map(student -> {
                    List<Attempt> studentAttempts = attemptsByStudent.getOrDefault(student, Collections.emptyList());
                    double avgScore = studentAttempts.stream()
                            .filter(a -> a.getScore() != null)
                            .mapToInt(Attempt::getScore)
                            .average()
                            .orElse(0.0);

                    List<String> quizNames = studentAttempts.stream()
                            .map(a -> a.getQuiz().getTitle())
                            .distinct()
                            .collect(Collectors.toList());

                    List<String> attemptStatuses = studentAttempts.stream()
                            .map(a -> a.getStatus().getValue())
                            .distinct()
                            .collect(Collectors.toList());

                    String cls = Optional.ofNullable(student.getStudentClass()).orElse("Unknown");
                    return new StudentScoreDTO(
                            student.getId(),
                            student.getName(),
                            student.getEmail(),
                            student.getDepartment(),
                            cls,
                            avgScore,
                            quizNames,
                            attemptStatuses
                    );
                })
                .collect(Collectors.toList());

        // Sort by avg score and name based on order param
        Comparator<StudentScoreDTO> comparator = Comparator.comparing(StudentScoreDTO::avgScore);
        if (!"asc".equalsIgnoreCase(order)) {
            comparator = comparator.reversed();
        }
        comparator = comparator.thenComparing(
                Comparator.comparing(StudentScoreDTO::name,
                        Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER)));

        students.sort(comparator);
        return students;
    }



}