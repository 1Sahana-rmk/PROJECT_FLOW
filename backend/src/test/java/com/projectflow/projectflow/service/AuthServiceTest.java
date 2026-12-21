package com.projectflow.projectflow.service;

import com.projectflow.projectflow.dto.LoginRequest;
import com.projectflow.projectflow.dto.RegisterRequest;
import com.projectflow.projectflow.dto.UserProfileResponse;
import com.projectflow.projectflow.entity.RevokedToken;
import com.projectflow.projectflow.entity.User;
import com.projectflow.projectflow.entity.UserRole;
import com.projectflow.projectflow.exception.DuplicateEmailException;
import com.projectflow.projectflow.exception.InvalidCredentialsException;
import com.projectflow.projectflow.repository.UserRepository;
import com.projectflow.projectflow.repository.RevokedTokenRepository;
import com.projectflow.projectflow.security.JwtService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.projectflow.projectflow.dto.UserProfileResponse;
import com.projectflow.projectflow.entity.UserRole;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.projectflow.projectflow.entity.RevokedToken;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private RevokedTokenRepository revokedTokenRepository;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_ShouldSaveUser_WhenDetailsAreValid() {

        // Arrange
        RegisterRequest request = new RegisterRequest();
        request.setName("Sahana");
        request.setEmail("SAHANA@example.com");
        request.setPassword("TestPass123");

        when(userRepository.existsByEmail("sahana@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("TestPass123"))
                .thenReturn("encryptedPassword");

        // Act
        String result = authService.register(request);

        // Assert
        assertEquals("User registered successfully", result);

        verify(userRepository).save(any(User.class));

        verify(passwordEncoder).encode("TestPass123");
    }
    @Test
void register_ShouldThrowException_WhenEmailAlreadyExists() {

    // Arrange
    RegisterRequest request = new RegisterRequest();
    request.setName("Sahana");
    request.setEmail("sahana@example.com");
    request.setPassword("TestPass123");

    when(userRepository.existsByEmail("sahana@example.com"))
            .thenReturn(true);

    // Act & Assert
    assertThrows(
            DuplicateEmailException.class,
            () -> authService.register(request)
    );

    verify(userRepository, never()).save(any(User.class));
}
@Test
void register_ShouldThrowException_WhenPasswordIsTooShort() {

    // Arrange
    RegisterRequest request = new RegisterRequest();
    request.setName("Sahana");
    request.setEmail("sahana@example.com");
    request.setPassword("123");

    // Act & Assert
    assertThrows(
            IllegalArgumentException.class,
            () -> authService.register(request)
    );

    verify(userRepository, never()).save(any(User.class));
}
@Test
void login_ShouldReturnToken_WhenCredentialsAreValid() {

    // Arrange
    LoginRequest request = new LoginRequest();
    request.setEmail("SAHANA@example.com");
    request.setPassword("TestPass123");

    User user = new User();
    user.setEmail("sahana@example.com");
    user.setPasswordHash("encryptedPassword");

    when(userRepository.findByEmail("sahana@example.com"))
            .thenReturn(Optional.of(user));

    when(passwordEncoder.matches(
            "TestPass123", "encryptedPassword"))
            .thenReturn(true);

    when(jwtService.generateToken("sahana@example.com"))
            .thenReturn("mock-jwt-token");

    // Act
    String result = authService.login(request);

    // Assert
    assertEquals("mock-jwt-token", result);

    verify(jwtService).generateToken("sahana@example.com");
}
@Test
void login_ShouldThrowException_WhenPasswordIsIncorrect() {

    LoginRequest request = new LoginRequest();
    request.setEmail("sahana@example.com");
    request.setPassword("WrongPassword");

    User user = new User();
    user.setEmail("sahana@example.com");
    user.setPasswordHash("encryptedPassword");

    when(userRepository.findByEmail("sahana@example.com"))
            .thenReturn(Optional.of(user));

    when(passwordEncoder.matches(
            "WrongPassword", "encryptedPassword"))
            .thenReturn(false);

    assertThrows(
            InvalidCredentialsException.class,
            () -> authService.login(request)
    );

    verify(jwtService, never()).generateToken(anyString());
}
@Test
void login_ShouldThrowException_WhenEmailDoesNotExist() {

    LoginRequest request = new LoginRequest();
    request.setEmail("unknown@example.com");
    request.setPassword("TestPass123");

    when(userRepository.findByEmail("unknown@example.com"))
            .thenReturn(Optional.empty());

    assertThrows(
            InvalidCredentialsException.class,
            () -> authService.login(request)
    );

    verify(passwordEncoder, never()).matches(anyString(), anyString());
    verify(jwtService, never()).generateToken(anyString());
}
@Test
void getCurrentUser_ShouldReturnProfile_WhenUserExists() {

    User user = new User();
    user.setName("Sahana");
    user.setEmail("sahana@example.com");
    user.setRole(UserRole.USER);

    when(userRepository.findByEmail("sahana@example.com"))
            .thenReturn(Optional.of(user));

    UserProfileResponse result =
            authService.getCurrentUser("sahana@example.com");

    assertEquals("Sahana", result.getName());
    assertEquals("sahana@example.com", result.getEmail());
    assertEquals("USER", result.getRole());
}
@Test
void getCurrentUser_ShouldThrowException_WhenUserDoesNotExist() {

    when(userRepository.findByEmail("unknown@example.com"))
            .thenReturn(Optional.empty());

    assertThrows(
            IllegalArgumentException.class,
            () -> authService.getCurrentUser("unknown@example.com")
    );
}
@Test
void logout_ShouldSaveRevokedToken_WhenTokenIsValid() {

    String token = "mock-jwt-token";

    Date expiry = new Date(System.currentTimeMillis() + 3600000);

    when(revokedTokenRepository.existsByToken(token))
            .thenReturn(false);

    when(jwtService.extractExpiration(token))
            .thenReturn(expiry);

    authService.logout(token);

    verify(revokedTokenRepository).save(any(RevokedToken.class));
}
@Test
void logout_ShouldNotSaveAgain_WhenTokenIsAlreadyRevoked() {

    String token = "mock-jwt-token";

    when(revokedTokenRepository.existsByToken(token))
            .thenReturn(true);

    authService.logout(token);

    verify(revokedTokenRepository, never())
            .save(any(RevokedToken.class));

    verify(jwtService, never()).extractExpiration(token);
}
@Test
void logout_ShouldThrowException_WhenTokenIsEmpty() {

    assertThrows(
            IllegalArgumentException.class,
            () -> authService.logout("")
    );

    verify(revokedTokenRepository, never())
            .save(any(RevokedToken.class));
}
}