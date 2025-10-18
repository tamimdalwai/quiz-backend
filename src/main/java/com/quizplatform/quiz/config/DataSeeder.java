package com.quizplatform.quiz.config;

import com.quizplatform.quiz.dto.Role;
import com.quizplatform.quiz.entity.User;
import com.quizplatform.quiz.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedUsers(UserRepository repo, PasswordEncoder encoder) {
        return args -> {
            if (!repo.existsByEmail("admin@quiz.com")) {
                User admin = User.builder()
                        .name("Admin User")
                        .email("admin@quiz.com")
                        .password(encoder.encode("Admin@123"))
                        .role(Role.ADMIN)
                        .build();
                repo.save(admin);
            }
        };
    }
}
