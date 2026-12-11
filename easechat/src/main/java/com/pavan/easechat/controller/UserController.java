
package com.pavan.easechat.controller;

import com.pavan.easechat.dto.AuthResponse;
import com.pavan.easechat.dto.LoginRequest;
import com.pavan.easechat.dto.RegisterRequest;
import com.pavan.easechat.dto.UserSearchResponse;
import com.pavan.easechat.entity.User;
import com.pavan.easechat.service.JwtService;
import com.pavan.easechat.service.UserService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final JwtService jwtService;

    public UserController(
            UserService userService,
            JwtService jwtService) {

        this.userService = userService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public String register(@Valid @RequestBody RegisterRequest request) {

        User user = userService.registerUser(request);

        return "User registered successfully! ID: " + user.getId();
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {

        User user = userService.loginUser(request);

        String token = jwtService.generateToken(user.getEmail());

        return new AuthResponse(token);
    }

    @GetMapping("/me")
    public Map<String, String> getCurrentUser(
            Authentication authentication) {

        User user = (User) authentication.getPrincipal();

        String language = user.getPreferredLanguage();

        if (language == null || language.isBlank()) {
            language = "English";
        }

        return Map.of(
                "username", user.getUsername(),
                "email", user.getEmail(),
                "preferredLanguage", language
        );
    }

    @PutMapping("/language")
    public Map<String, String> updateLanguage(
            @RequestBody Map<String, String> request,
            Authentication authentication) {
        System.out.println(">>> LANGUAGE UPDATE CONTROLLER REACHED");
        User currentUser = (User) authentication.getPrincipal();

        String language = request.get("preferredLanguage");

        User updatedUser = userService.updatePreferredLanguage(
                currentUser.getEmail(),
                language
        );

        return Map.of(
                "message", "Language preference updated successfully",
                "preferredLanguage", updatedUser.getPreferredLanguage()
        );
    }

    @GetMapping("/search")
    public List<UserSearchResponse> searchUsers(
            @RequestParam String username,
            Authentication authentication) {

        User currentUser = (User) authentication.getPrincipal();

        return userService.searchUsers(
                        username,
                        currentUser.getId()
                ).stream()
                .map(user -> new UserSearchResponse(
                        user.getId(),
                        user.getUsername()
                ))
                .toList();
    }
}
