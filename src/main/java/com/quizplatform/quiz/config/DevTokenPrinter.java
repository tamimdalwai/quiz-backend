// src/main/java/com/quizplatform/quiz/config/DevTokenPrinter.java
package com.quizplatform.quiz.config;

import com.quizplatform.quiz.security.JwtTokenProvider;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.Collections;

@Configuration
public class DevTokenPrinter {

    @Bean
    CommandLineRunner printToken(JwtTokenProvider tokens) {
        return args -> {
            // IMPORTANT: set this to an email that EXISTS in your users table
            String subjectEmail = "admin@quiz.com";
            var auth = new UsernamePasswordAuthenticationToken(subjectEmail, null, Collections.emptyList());
            String demo = tokens.generateToken(auth);
            System.out.println("DEV JWT (use as Authorization: Bearer ...): " + demo + " for " + subjectEmail);
        };
    }
}
