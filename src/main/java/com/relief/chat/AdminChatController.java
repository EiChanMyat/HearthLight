package com.relief.chat;

import com.relief.auth.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Chat for coordinators. Everything under /api/admin is for coordinators only (see SecurityConfig). */
@RestController
@RequestMapping("/api/admin/chat")
@RequiredArgsConstructor
public class AdminChatController {
    private final ChatService service;

    @GetMapping("/threads")
    public List<ChatService.ThreadSummary> threads() {
        return service.threads();
    }

    @GetMapping("/unread")
    public Map<String, Long> unread() {
        return Map.of("unread", service.unreadForCoordinators());
    }

    @GetMapping("/{userId}/messages")
    public List<ChatMessage> messages(@PathVariable Long userId, @RequestParam(defaultValue = "0") long after) {
        return service.messagesFor(userId, true, after);
    }

    @PostMapping("/{userId}/messages")
    public ChatMessage send(@PathVariable Long userId, @RequestBody ChatController.SendBody body, @AuthenticationPrincipal Jwt jwt) {
        return service.send(userId, CurrentUser.id(jwt), true, body.text());
    }
}
