package com.projectflow.projectflow.service;

import com.projectflow.projectflow.dto.UserProfileResponse;
import com.projectflow.projectflow.dto.RegisterRequest;
import com.projectflow.projectflow.dto.LoginRequest;

import com.projectflow.projectflow.entity.User;
import com.projectflow.projectflow.entity.UserRole;
import com.projectflow.projectflow.entity.RevokedToken;

import com.projectflow.projectflow.repository.UserRepository;
import com.projectflow.projectflow.repository.RevokedTokenRepository;

import com.projectflow.projectflow.exception.DuplicateEmailException;
import com.projectflow.projectflow.exception.InvalidCredentialsException;
import com.projectflow.projectflow.security.JwtService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Date;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RevokedTokenRepository revokedTokenRepository;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RevokedTokenRepository revokedTokenRepository) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.revokedTokenRepository = revokedTokenRepository;
    }

    // USER REGISTRATION
    public String register(RegisterRequest request) {

        if (request.getName() == null || request.getName().isBlank()) {
            throw new IllegalArgumentException("Name is required");
        }

        if (request.getEmail() == null || request.getEmail().isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }

        if (request.getPassword() == null ||
                request.getPassword().length() < 8) {

            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters"
            );
        }

        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException(
                    "Email is already registered"
            );
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPasswordHash(
                passwordEncoder.encode(request.getPassword())
        );
        user.setRole(UserRole.USER);

        userRepository.save(user);

        return "User registered successfully";
    }

    // USER LOGIN
    public String login(LoginRequest request) {

        if (request.getEmail() == null ||
                request.getEmail().isBlank()) {

            throw new IllegalArgumentException("Email is required");
        }

        if (request.getPassword() == null ||
                request.getPassword().isBlank()) {

            throw new IllegalArgumentException("Password is required");
        }

        String email = request.getEmail().trim().toLowerCase();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new InvalidCredentialsException(
                                "Invalid email or password"
                        )
                );

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPasswordHash())) {

            throw new InvalidCredentialsException(
                    "Invalid email or password"
            );
        }

        return jwtService.generateToken(user.getEmail());
    }

    // GET CURRENT USER PROFILE
    public UserProfileResponse getCurrentUser(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found")
                );

        return new UserProfileResponse(user);
    }

    // LOGOUT AND REVOKE JWT
    public void logout(String token) {

        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Token is required");
        }

        if (revokedTokenRepository.existsByToken(token)) {
            return;
        }

        Date expiry = jwtService.extractExpiration(token);

        LocalDateTime expiryDate = expiry.toInstant()
                .atZone(ZoneOffset.UTC)
                .toLocalDateTime();

        RevokedToken revokedToken =
                new RevokedToken(token, expiryDate);

        revokedTokenRepository.save(revokedToken);
    }
}