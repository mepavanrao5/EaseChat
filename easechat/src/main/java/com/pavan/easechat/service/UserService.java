
package com.pavan.easechat.service;

import com.pavan.easechat.dto.RegisterRequest;
import com.pavan.easechat.dto.LoginRequest;
import com.pavan.easechat.entity.User;
import com.pavan.easechat.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private static final Set<String> SUPPORTED_LANGUAGES = Set.of(
            "English",
            "Hindi",
            "Odia",
            "Bengali",
            "Tamil",
            "Telugu",
            "Kannada",
            "Malayalam",
            "Marathi",
            "Gujarati",
            "Punjabi",
            "Urdu",
            "Spanish",
            "French",
            "German",
            "Japanese",
            "Korean",
            "Chinese",
            "Arabic",
            "Portuguese",
            "Russian"
    );

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User registerUser(RegisterRequest request) {

        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("Email already registered");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setCreatedAt(LocalDateTime.now());

        return userRepository.save(user);
    }

    public User loginUser(LoginRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException("Invalid email or password"));

        if (!passwordEncoder.matches(
                request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid email or password");
        }

        return user;
    }

    public List<User> searchUsers(String username, Long currentUserId) {

        if (username == null || username.isBlank()) {
            return List.of();
        }

        return userRepository.findByUsernameContainingIgnoreCaseAndIdNot(
                username.trim(),
                currentUserId
        );
    }

    public User updatePreferredLanguage(String email, String language) {

        if (language == null || !SUPPORTED_LANGUAGES.contains(language)) {
            throw new IllegalArgumentException("Unsupported language");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setPreferredLanguage(language);

        return userRepository.save(user);
    }

    public boolean isSupportedLanguage(String language) {
        return SUPPORTED_LANGUAGES.contains(language);
    }
}
