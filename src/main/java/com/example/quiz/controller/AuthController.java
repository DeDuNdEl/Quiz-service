package com.example.quiz.controller;

import com.example.quiz.dto.QuizDtos.RegisterRequest;
import com.example.quiz.dto.QuizDtos.UserInfoDto;
import com.example.quiz.entity.User;
import com.example.quiz.service.QuizService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final QuizService quizService;

    public AuthController(QuizService quizService) {
        this.quizService = quizService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserInfoDto register(@Valid @RequestBody RegisterRequest request) {
        return quizService.register(request);
    }

    @GetMapping("/me")
    public UserInfoDto me(Authentication authentication) {
        User user = quizService.getUserByUsername(authentication.getName());
        return new UserInfoDto(user.getUsername(), user.getFullName(), user.getRole().name());
    }
}
