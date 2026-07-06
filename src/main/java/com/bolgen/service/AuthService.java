package com.bolgen.service;

import com.bolgen.dto.AuthResponse;
import com.bolgen.dto.LoginRequest;
import com.bolgen.dto.RegisterRequest;
import com.bolgen.entity.User;
import com.bolgen.repository.CompanyUserRepository;
import com.bolgen.repository.UserRepository;
import com.bolgen.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final CompanyUserRepository companyUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        // Hash the password before saving — never store plain text
        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .build();

        userRepository.save(user);

        String token = jwtUtil.generateToken(user.getEmail());

        return AuthResponse.builder()
                .token(token)
                .userId(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .roles(getRoles(user.getId()))
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        // AuthenticationManager checks email exists and password matches hash
        // Throws AuthenticationException automatically if invalid
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        String token = jwtUtil.generateToken(user.getEmail());

        return AuthResponse.builder()
                .token(token)
                .userId(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .roles(getRoles(user.getId()))
                .build();
    }

    private List<String> getRoles(Long userId) {
        return companyUserRepository.findByUserId(userId)
                .stream()
                .map(cu -> cu.getRole().name())
                .distinct()
                .toList();
    }
}
