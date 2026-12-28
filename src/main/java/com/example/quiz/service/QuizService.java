package com.example.quiz.service;

import com.example.quiz.dto.QuizDtos.*;
import com.example.quiz.entity.*;
import com.example.quiz.exception.ApiException;
import com.example.quiz.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
public class QuizService {

    private final UserRepository userRepository;
    private final QuizTestRepository testRepository;
    private final AttemptRepository attemptRepository;
    private final PasswordEncoder passwordEncoder;

    public QuizService(UserRepository userRepository,
                       QuizTestRepository testRepository,
                       AttemptRepository attemptRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.testRepository = testRepository;
        this.attemptRepository = attemptRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserInfoDto register(RegisterRequest req) {
        String username = req.username().trim();
        if (userRepository.findByUsername(username).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Пользователь с логином '" + username + "' уже существует");
        }

        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setFullName(req.fullName().trim());
        user.setRole(req.role());

        User saved = userRepository.save(user);
        return new UserInfoDto(saved.getUsername(), saved.getFullName(), saved.getRole().name());
    }

    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Пользователь не найден"));
    }

    @Transactional
    public TeacherTestDto createTest(CreateTestRequest req, String teacherUsername) {
        User author = getUserByUsername(teacherUsername);

        QuizTest test = new QuizTest();
        test.setTitle(req.title().trim());
        test.setShareCode(generateUniqueCode());
        test.setStatus(TestStatus.OPEN);
        test.setAuthor(author);

        for (int i = 0; i < req.questions().size(); i++) {
            CreateQuestionRequest qReq = req.questions().get(i);
            long correctCount = qReq.options().stream().filter(CreateOptionRequest::correct).count();
            if (qReq.options().size() < 2 || correctCount != 1) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "В вопросе #" + (i + 1) + " должно быть минимум 2 варианта и ровно 1 правильный ответ");
            }

            Question question = new Question();
            question.setTest(test);
            question.setText(qReq.text().trim());
            question.setOrderNum(i + 1);

            for (CreateOptionRequest oReq : qReq.options()) {
                Option option = new Option();
                option.setQuestion(question);
                option.setText(oReq.text().trim());
                option.setCorrect(oReq.correct());
                question.getOptions().add(option);
            }
            test.getQuestions().add(question);
        }

        QuizTest saved = testRepository.save(test);
        return toTeacherTestDto(saved);
    }

    @Transactional(readOnly = true)
    public List<TeacherTestDto> getTeacherTests(String teacherUsername) {
        User author = getUserByUsername(teacherUsername);
        return testRepository.findAllByAuthorIdOrderByCreatedAtDesc(author.getId()).stream()
                .map(this::toTeacherTestDto)
                .toList();
    }

    @Transactional
    public TeacherTestDto closeTest(Long testId, String teacherUsername) {
        User author = getUserByUsername(teacherUsername);
        QuizTest test = testRepository.findById(testId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Тест не найден"));

        if (!test.getAuthor().getId().equals(author.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Закрыть тест может только его создатель");
        }

        test.setStatus(TestStatus.CLOSED);
        return toTeacherTestDto(testRepository.save(test));
    }

    @Transactional(readOnly = true)
    public StudentTestDto getTestByShareCode(String shareCode) {
        QuizTest test = testRepository.findByShareCode(shareCode.trim().toUpperCase())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Тест с кодом '" + shareCode + "' не найден"));

        List<StudentQuestionDto> questions = test.getQuestions().stream()
                .map(q -> new StudentQuestionDto(
                        q.getId(),
                        q.getText(),
                        q.getOptions().stream().map(o -> new StudentOptionDto(o.getId(), o.getText())).toList()
                ))
                .toList();

        return new StudentTestDto(test.getId(), test.getTitle(), test.getShareCode(), test.getStatus().name(), questions);
    }

    @Transactional
    public SubmitAttemptResponse submitAttempt(String shareCode, SubmitAttemptRequest req, String studentUsername) {
        User student = getUserByUsername(studentUsername);
        QuizTest test = testRepository.findByShareCode(shareCode.trim().toUpperCase())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Тест не найден"));

        if (test.getStatus() == TestStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "Тест закрыт преподавателем. Отправка ответов отклонена.");
        }

        if (attemptRepository.existsByTestIdAndStudentId(test.getId(), student.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "Вы уже проходили этот тест. Повторная отправка запрещена.");
        }

        Map<Long, Long> chosenMap = req.answers().stream()
                .collect(Collectors.toMap(AnswerItemRequest::questionId, AnswerItemRequest::selectedOptionId, (a, b) -> b));

        if (chosenMap.size() != test.getQuestions().size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Необходимо ответить на все вопросы теста");
        }

        Attempt attempt = new Attempt();
        attempt.setTest(test);
        attempt.setStudent(student);
        attempt.setMaxScore(test.getQuestions().size());

        int score = 0;
        List<String> wrongQuestions = new ArrayList<>();

        for (Question q : test.getQuestions()) {
            Long chosenOptionId = chosenMap.get(q.getId());
            if (chosenOptionId == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Не выбран ответ на вопрос: " + q.getText());
            }

            Option chosenOption = q.getOptions().stream()
                    .filter(o -> o.getId().equals(chosenOptionId))
                    .findFirst()
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Вариант ответа не принадлежит вопросу"));

            AttemptAnswer ans = new AttemptAnswer();
            ans.setAttempt(attempt);
            ans.setQuestion(q);
            ans.setSelectedOption(chosenOption);
            ans.setCorrect(chosenOption.isCorrect());
            attempt.getAnswers().add(ans);

            if (chosenOption.isCorrect()) {
                score++;
            } else {
                wrongQuestions.add(q.getText());
            }
        }

        attempt.setScore(score);
        attemptRepository.save(attempt);

        return new SubmitAttemptResponse(score, test.getQuestions().size(), wrongQuestions);
    }

    private TeacherTestDto toTeacherTestDto(QuizTest test) {
        List<Attempt> attempts = attemptRepository.findAllByTestIdOrderBySubmittedAtAsc(test.getId());
        List<StudentAttemptResultDto> results = attempts.stream()
                .map(a -> {
                    List<String> wrongs = a.getAnswers().stream()
                            .filter(ans -> !ans.isCorrect())
                            .map(ans -> ans.getQuestion().getText())
                            .toList();

                    List<AttemptAnswerDetailDto> details = a.getAnswers().stream()
                            .sorted(Comparator.comparingInt(ans -> ans.getQuestion().getOrderNum()))
                            .map(ans -> {
                                String correctText = ans.getQuestion().getOptions().stream()
                                        .filter(Option::isCorrect)
                                        .map(Option::getText)
                                        .findFirst()
                                        .orElse("");
                                return new AttemptAnswerDetailDto(
                                        ans.getQuestion().getText(),
                                        ans.getSelectedOption().getText(),
                                        correctText,
                                        ans.isCorrect()
                                );
                            })
                            .toList();

                    return new StudentAttemptResultDto(
                            a.getStudent().getFullName(),
                            a.getScore(),
                            a.getMaxScore(),
                            wrongs,
                            details
                    );
                })
                .toList();

        return new TeacherTestDto(test.getId(), test.getTitle(), test.getShareCode(), test.getStatus().name(), results);
    }

    private String generateUniqueCode() {
        String code;
        do {
            code = "QUIZ-" + ThreadLocalRandom.current().nextInt(1000, 9999);
        } while (testRepository.existsByShareCode(code));
        return code;
    }
}
