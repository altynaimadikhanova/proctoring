package com.proctorguard.ai.service;

import com.proctorguard.ai.dto.LoginRequest;
import com.proctorguard.ai.dto.RegisterRequest;
import com.proctorguard.ai.entity.User;
import com.proctorguard.ai.enums.Role;
import com.proctorguard.ai.repository.UserRepository;
import com.proctorguard.ai.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtService jwtService;
    @Mock private AuditLogService auditLogService;
    @InjectMocks private AuthService authService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(1L)
                .fullName("Student One")
                .email("student@example.com")
                .password("encoded")
                .role(Role.STUDENT)
                .build();
    }

    @Test
    void registerShouldAlwaysCreateStudentAndReturnToken() {
        when(userRepository.existsByEmail("student@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User arg = invocation.getArgument(0);
            arg.setId(1L);
            return arg;
        });
        when(jwtService.generateToken("student@example.com")).thenReturn("token");

        var response = authService.register(new RegisterRequest("Student One", "student@example.com", "password123", Role.ADMIN));
        assertEquals("token", response.token());
        assertEquals(Role.STUDENT, response.role());
    }

    @Test
    void loginShouldReturnToken() {
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken("student@example.com")).thenReturn("token");

        var response = authService.login(new LoginRequest("student@example.com", "password123"));
        assertEquals("token", response.token());
        verify(authenticationManager, times(1)).authenticate(any());
    }
}
