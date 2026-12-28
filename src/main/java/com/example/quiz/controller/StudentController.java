package com.example.quiz.controller;

import com.example.quiz.dto.QuizDtos.*;
import com.example.quiz.service.QuizService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/student/tests")
public class StudentController {

    private final QuizService quizService;

    public StudentController(QuizService quizService) {
        this.quizService = quizService;
    }

    @GetMapping("/{shareCode}")
    public StudentTestDto getTest(@PathVariable String shareCode) {
        return quizService.getTestByShareCode(shareCode);
    }

    @PostMapping("/{shareCode}/submit")
    @ResponseStatus(HttpStatus.CREATED)
    public SubmitAttemptResponse submitAttempt(
            @PathVariable String shareCode,
            @Valid @RequestBody SubmitAttemptRequest request,
            Authentication auth
    ) {
        return quizService.submitAttempt(shareCode, request, auth.getName());
    }
}
