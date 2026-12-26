
package com.airline.airline_management.service;

import com.airline.airline_management.entity.PasswordResetToken;
import com.airline.airline_management.entity.User;
import com.airline.airline_management.repository.PasswordResetTokenRepository;
import com.airline.airline_management.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
public class PasswordResetService {

    private static final int TOKEN_EXPIRY_MINUTES = 15;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;

    private final SecureRandom secureRandom = new SecureRandom();

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public String createResetToken(String email) {

        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null) {
            return null;
        }

        // Delete previous reset tokens for this user.
        tokenRepository.deleteAllByUser(user);

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        PasswordResetToken resetToken = PasswordResetToken.builder()
                .tokenHash(hashToken(rawToken))
                .user(user)
                .expiryDate(
                        LocalDateTime.now()
                                .plusMinutes(TOKEN_EXPIRY_MINUTES)
                )
                .used(false)
                .build();

        tokenRepository.save(resetToken);

        // Return the raw token only for email delivery.
        return rawToken;
    }

    @Transactional
    public boolean resetPassword(
            String rawToken,
            String newPassword
    ) {

        String hashedToken = hashToken(rawToken);

        PasswordResetToken resetToken =
                tokenRepository.findByTokenHash(hashedToken)
                        .orElse(null);

        if (resetToken == null
                || resetToken.isUsed()
                || !resetToken.getExpiryDate().isAfter(LocalDateTime.now())) {
            return false;
        }

        User user = resetToken.getUser();

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        resetToken.setUsed(true);
        tokenRepository.save(resetToken);

        return true;
    }

    private String hashToken(String token) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getEncoder().encodeToString(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to hash reset token",
                    exception
            );
        }
    }
}
