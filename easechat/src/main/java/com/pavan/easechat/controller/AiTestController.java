
package com.pavan.easechat.controller;

import com.pavan.easechat.service.GeminiService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiTestController {

    private final GeminiService geminiService;

    public AiTestController(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    @PostMapping("/correct")
    public Map<String, String> correctMessage(
            @RequestBody Map<String, String> request) {

        String original = request.get("message");

        if (original == null || original.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Message cannot be empty"
            );
        }

        if (original.length() > 2000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Message is too long"
            );
        }

        String corrected = geminiService.correctMessage(original);

        return Map.of("corrected", corrected);
    }
}
