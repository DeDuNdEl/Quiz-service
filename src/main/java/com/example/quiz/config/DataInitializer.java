package com.example.quiz.config;

import com.example.quiz.entity.Role;
import com.example.quiz.entity.User;
import com.example.quiz.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        createUserIfNotExists("teacher", "1234", "Иванов Иван", Role.TEACHER);
        createUserIfNotExists("student1", "1234", "Петров Алексей", Role.STUDENT);
        createUserIfNotExists("student2", "1234", "Смирнова Анна", Role.STUDENT);
    }

    private void createUserIfNotExists(String username, String rawPassword, String fullName, Role role) {
        if (userRepository.findByUsername(username).isEmpty()) {
            User user = new User();
            user.setUsername(username);
            user.setPasswordHash(passwordEncoder.encode(rawPassword));
            user.setFullName(fullName);
            user.setRole(role);
            userRepository.save(user);
        }
    }
}
