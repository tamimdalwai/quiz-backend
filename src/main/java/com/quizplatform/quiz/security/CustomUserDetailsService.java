// src/main/java/com/quizplatform/quiz/security/CustomUserDetailsService.java
package com.quizplatform.quiz.security;

import com.quizplatform.quiz.entity.User;
import com.quizplatform.quiz.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository repo;

    public CustomUserDetailsService(UserRepository repo) {
        this.repo = repo;
    }


    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User u = repo.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("user '" + email + "' not found"));

        // Map enum role to ROLE_ authority
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name()));
        // Build a Spring Security UserDetails instance
        return org.springframework.security.core.userdetails.User
                .withUsername(u.getEmail())
                .password(u.getPassword())
                .authorities(authorities)
                .accountExpired(false)
                .accountLocked(false)
                .credentialsExpired(false)
                .disabled(false)
                .build();
    }
}
