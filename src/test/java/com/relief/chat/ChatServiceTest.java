package com.relief.chat;

import com.relief.auth.AppUser;
import com.relief.auth.AppUserRepository;
import com.relief.auth.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ChatServiceTest {
    private final List<ChatMessage> store = new ArrayList<>();
    private final List<AppUser> people = new ArrayList<>();
    private ChatService service;

    private AppUser person(long id, String name, Role role) {
        AppUser u = new AppUser();
        u.setId(id);
        u.setName(name);
        u.setRole(role);
        people.add(u);
        return u;
    }

    @BeforeEach
    void setUp() {
        ChatMessageRepository messages = mock(ChatMessageRepository.class);
        AppUserRepository users = mock(AppUserRepository.class);
        long[] next = {1};
        when(messages.save(any())).thenAnswer(inv -> {
            ChatMessage m = inv.getArgument(0);
            m.setId(next[0]++);
            store.add(m);
            return m;
        });
        when(messages.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        when(messages.findByUserIdAndIdGreaterThanOrderByIdAsc(any(), any())).thenAnswer(inv ->
                store.stream().filter(m -> m.getUserId().equals(inv.getArgument(0)) && m.getId() > (Long) inv.getArgument(1)).toList());
        when(messages.findByFromCoordinatorFalseAndReadAtIsNull()).thenAnswer(inv ->
                store.stream().filter(m -> !m.isFromCoordinator() && m.getReadAt() == null).toList());
        when(messages.findTopByUserIdOrderByIdDesc(any())).thenAnswer(inv ->
                store.stream().filter(m -> m.getUserId().equals(inv.getArgument(0))).reduce((a, b) -> b));
        when(users.findById(any())).thenAnswer(inv ->
                people.stream().filter(u -> u.getId().equals(inv.getArgument(0))).findFirst());
        when(users.findAll()).thenAnswer(inv -> new ArrayList<>(people));
        service = new ChatService(messages, users);
        person(1, "Admin", Role.COORDINATOR);
        person(2, "Donor", Role.DONOR);
        person(3, "Requester", Role.REQUESTER);
    }

    @Test
    void donorAndRequesterGetSeparateThreadsWithTheCoordinator() {
        service.send(2L, 2L, false, "I have rice");
        service.send(3L, 3L, false, "We need water");
        service.send(2L, 1L, true, "Thank you, where can we collect it?");

        assertEquals(2, service.messagesFor(2L, false, 0).size());
        assertEquals(1, service.messagesFor(3L, false, 0).size());
        assertTrue(service.messagesFor(3L, false, 0).stream().noneMatch(m -> m.getBody().contains("rice")));
    }

    @Test
    void unreadCountsClearWhenTheOtherSideOpensTheThread() {
        service.send(2L, 2L, false, "Hello");
        assertEquals(1, service.unreadForCoordinators());
        service.messagesFor(2L, true, 0);
        assertEquals(0, service.unreadForCoordinators());
    }

    @Test
    void threadsListEveryDonorAndRequesterButNoCoordinator() {
        service.send(3L, 3L, false, "Help");
        List<ChatService.ThreadSummary> t = service.threads();
        assertEquals(2, t.size());
        assertEquals("Requester", t.get(0).name()); // newest message first
        assertEquals(1, t.get(0).unread());
    }

    @Test
    void emptyLongOrMisaddressedMessagesAreRejected() {
        assertThrows(ResponseStatusException.class, () -> service.send(2L, 2L, false, "   "));
        assertThrows(ResponseStatusException.class, () -> service.send(2L, 2L, false, "x".repeat(ChatService.MAX_LENGTH + 1)));
        assertThrows(ResponseStatusException.class, () -> service.send(1L, 1L, true, "to myself")); // a coordinator has no thread
        assertThrows(ResponseStatusException.class, () -> service.send(99L, 1L, true, "nobody"));
    }
}
