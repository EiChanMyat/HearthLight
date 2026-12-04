package com.relief.chat;

import com.relief.auth.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Chat for donors and requesters: they only ever talk to the coordinators, in their own thread.
 * The thread is always the signed-in person's, never one the browser names. (SecurityConfig keeps coordinators out of here.)
 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {
    public record SendBody(String text) {
    }

    private final ChatService service;

    @GetMapping("/messages")
    public List<ChatMessage> messages(@RequestParam(defaultValue = "0") long after, @AuthenticationPrincipal Jwt jwt) {
        return service.messagesFor(CurrentUser.id(jwt), false, after);
    }

    @PostMapping("/messages")
    public ChatMessage send(@RequestBody SendBody body, @AuthenticationPrincipal Jwt jwt) {
        Long me = CurrentUser.id(jwt);
        return service.send(me, me, false, body.text());
    }

    @GetMapping("/unread")
    public Map<String, Long> unread(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("unread", service.unreadForUser(CurrentUser.id(jwt)));
    }
}
