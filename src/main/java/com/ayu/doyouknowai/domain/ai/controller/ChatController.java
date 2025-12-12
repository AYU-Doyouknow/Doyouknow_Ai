package com.ayu.doyouknowai.domain.ai.controller;

import com.ayu.doyouknowai.domain.ai.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;


@Slf4j
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/chat")
    public ResponseEntity<Map<String, String>> chat(@RequestBody Map<String, String> request) {

        String message = request.get("message");

        if (message == null || message.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "메시지가 비어 있습니다.")
            );
        }

        log.info("API 요청: {}", message);
        String response = chatService.chat(message);

        return ResponseEntity.ok(Map.of("response", response));
    }
}