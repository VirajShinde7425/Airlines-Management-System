
package com.airline.airline_management.controller;

import com.airline.airline_management.dto.AuthResponse;
import com.airline.airline_management.dto.RegisterRequest;
import com.airline.airline_management.dto.LoginRequest;
import com.airline.airline_management.dto.LoginResponse;
import com.airline.airline_management.dto.ForgotPasswordRequest;
import com.airline.airline_management.dto.ResetPasswordRequest;

import com.airline.airline_management.entity.User;

import com.airline.airline_management.service.AuthService;
import com.airline.airline_management.service.PasswordResetService;
import com.airline.airline_management.service.PasswordResetEmailService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final PasswordResetEmailService passwordResetEmailService;

    public AuthController(
            AuthService authService,
            PasswordResetService passwordResetService,
            PasswordResetEmailService passwordResetEmailService
    ) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
        this.passwordResetEmailService = passwordResetEmailService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        User user = authService.register(
                request.fullName(),
                request.email(),
                request.password(),
                request.phone()
        );

        AuthResponse response = new AuthResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.getCreatedAt()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse response = authService.login(
                request.email(),
                request.password()
        );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        String token = passwordResetService.createResetToken(
                request.email()
        );

        if (token != null) {
            passwordResetEmailService.sendResetEmail(
                    request.email(),
                    token
            );
        }

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "If an account exists with this email, "
                                + "a password reset link will be sent."
                )
        );
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        boolean resetSuccessful =
                passwordResetService.resetPassword(
                        request.token(),
                        request.newPassword()
                );

        if (!resetSuccessful) {
            return ResponseEntity.badRequest().body(
                    Map.of(
                            "message",
                            "Invalid or expired password reset link."
                    )
            );
        }

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Your password has been reset successfully. "
                                + "Please login with your new password."
                )
        );
    }
}
