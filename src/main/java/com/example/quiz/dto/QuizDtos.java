package com.example.quiz.dto;

import com.example.quiz.entity.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public class QuizDtos {

    public record UserInfoDto(String username, String fullName, String role) {}

    public record RegisterRequest(
            @NotBlank(message = "Укажите логин") String username,
            @NotBlank(message = "Укажите пароль") String password,
            @NotBlank(message = "Укажите ФИО") String fullName,
            @NotNull(message = "Выберите роль") Role role
    ) {}

    // Создание теста преподавателем
    public record CreateOptionRequest(@NotBlank(message = "Текст варианта не может быть пустым") String text, boolean correct) {}
    public record CreateQuestionRequest(
            @NotBlank(message = "Текст вопроса не может быть пустым") String text,
            @NotEmpty(message = "Добавьте варианты ответа") @Valid List<CreateOptionRequest> options
    ) {}
    public record CreateTestRequest(
            @NotBlank(message = "Укажите название теста") String title,
            @NotEmpty(message = "Добавьте хотя бы один вопрос") @Valid List<CreateQuestionRequest> questions
    ) {}

    // Детализация ответов ученика для преподавателя
    public record AttemptAnswerDetailDto(
            String questionText,
            String selectedOptionText,
            String correctOptionText,
            boolean correct
    ) {}

    public record StudentAttemptResultDto(
            String studentName,
            int score,
            int maxScore,
            List<String> wrongQuestions,
            List<AttemptAnswerDetailDto> details
    ) {}

    public record TeacherTestDto(Long id, String title, String shareCode, String status, List<StudentAttemptResultDto> results) {}

    // Выдача теста ученику (без флага correct)
    public record StudentOptionDto(Long id, String text) {}
    public record StudentQuestionDto(Long id, String text, List<StudentOptionDto> options) {}
    public record StudentTestDto(Long id, String title, String shareCode, String status, List<StudentQuestionDto> questions) {}

    // Отправка попытки учеником
    public record AnswerItemRequest(@NotNull Long questionId, @NotNull Long selectedOptionId) {}
    public record SubmitAttemptRequest(@NotEmpty(message = "Ответы не переданы") @Valid List<AnswerItemRequest> answers) {}
    public record SubmitAttemptResponse(int score, int maxScore, List<String> wrongQuestions) {}
}
