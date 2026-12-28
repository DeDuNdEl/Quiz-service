package com.example.quiz.controller;

import com.example.quiz.dto.QuizDtos.*;
import com.example.quiz.service.QuizService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teacher/tests")
public class TeacherController {

    private final QuizService quizService;

    public TeacherController(QuizService quizService) {
        this.quizService = quizService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeacherTestDto createTest(@Valid @RequestBody CreateTestRequest request, Authentication auth) {
        return quizService.createTest(request, auth.getName());
    }

    @GetMapping
    public List<TeacherTestDto> getMyTests(Authentication auth) {
        return quizService.getTeacherTests(auth.getName());
    }

    @PatchMapping("/{testId}/close")
    public TeacherTestDto closeTest(@PathVariable Long testId, Authentication auth) {
        return quizService.closeTest(testId, auth.getName());
    }
}
