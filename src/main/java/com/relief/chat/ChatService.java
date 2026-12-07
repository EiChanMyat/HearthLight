package com.relief.chat;

import com.relief.auth.AppUser;
import com.relief.auth.AppUserRepository;
import com.relief.auth.Role;
import com.relief.donation.Donation;
import com.relief.request.AidRequest;
import com.relief.request.RequestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

/**
 * Chat rules: a donor or a requester can talk to the coordinators, and the coordinators can talk to them.
 * A donor and a requester can never talk to each other, because every message sits in one person's thread
 * and a signed-in donor or requester can only ever open their own thread.
 */
@Service
@RequiredArgsConstructor
public class ChatService {
    public static final int MAX_LENGTH = 1000;

    private final ChatMessageRepository messages;
    private final AppUserRepository users;

    /** One row in the coordinator's list of conversations. */
    public record ThreadSummary(Long userId, String name, Role role, String lastText, Instant lastAt, long unread) {
    }

    /**
     * The messages of one thread that are newer than afterId. Opening them marks the other side's messages as read.
     * viewerIsCoordinator says who is looking.
     */
    @Transactional
    public List<ChatMessage> messagesFor(Long userId, boolean viewerIsCoordinator, long afterId) {
        List<ChatMessage> list = messages.findByUserIdAndIdGreaterThanOrderByIdAsc(userId, afterId);
        Instant now = Instant.now();
        List<ChatMessage> changed = new ArrayList<>();
        for (ChatMessage m : list) {
            if (m.isFromCoordinator() != viewerIsCoordinator && m.getReadAt() == null) {
                m.setReadAt(now);
                changed.add(m);
            }
        }
        if (!changed.isEmpty()) {
            messages.saveAll(changed);
        }
        return list;
    }

    @Transactional
    public ChatMessage send(Long userId, Long senderId, boolean fromCoordinator, String text) {
        String clean = text == null ? "" : text.trim();
        if (clean.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Write a message first.");
        }
        if (clean.length() > MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Messages can be at most " + MAX_LENGTH + " characters.");
        }
        AppUser owner = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "That person was not found."));
        if (owner.getRole() == Role.COORDINATOR) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Chats are between a coordinator and a donor or requester.");
        }
        AppUser sender = fromCoordinator
                ? users.findById(senderId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in again."))
                : owner;
        ChatMessage m = new ChatMessage();
        m.setUserId(userId);
        m.setSenderId(sender.getId());
        m.setSenderName(sender.getName());
        m.setFromCoordinator(fromCoordinator);
        m.setBody(clean);
        return messages.save(m);
    }

    /** Coordinators: every donor and requester, the ones with the newest message first. */
    @Transactional(readOnly = true)
    public List<ThreadSummary> threads() {
        Map<Long, Long> unread = new HashMap<>();
        for (ChatMessage m : messages.findByFromCoordinatorFalseAndReadAtIsNull()) {
            unread.merge(m.getUserId(), 1L, Long::sum);
        }
        List<ThreadSummary> out = new ArrayList<>();
        for (AppUser u : users.findAll()) {
            if (u.getRole() == Role.COORDINATOR) {
                continue;
            }
            ChatMessage last = messages.findTopByUserIdOrderByIdDesc(u.getId()).orElse(null);
            out.add(new ThreadSummary(u.getId(), u.getName(), u.getRole(),
                    last == null ? null : last.getBody(), last == null ? null : last.getCreatedAt(),
                    unread.getOrDefault(u.getId(), 0L)));
        }
        out.sort(Comparator.comparing((ThreadSummary t) -> t.lastAt() == null ? Instant.EPOCH : t.lastAt()).reversed()
                .thenComparing(ThreadSummary::name, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    // ---- Automatic updates: the person is told in their chat when something changes, so they do not have to keep checking.
    // These messages have no sender (senderId is empty) and are shown as "Hearthlight". The words are fixed English
    // sentences; the pages translate them (see i18n.js), so change a sentence here and there together.

    /** Posts one automatic message into this person's chat. A missing person (older demo data) is skipped. */
    @Transactional
    public void notifyUser(Long userId, String text) {
        if (userId == null) {
            return;
        }
        ChatMessage m = new ChatMessage();
        m.setUserId(userId);
        m.setSenderName("Hearthlight");
        m.setFromCoordinator(true);
        m.setBody(text);
        messages.save(m);
    }

    /** A coordinator moved a request along. MATCHED is skipped: the "aid sent" message covers it. */
    public void requestStatus(AidRequest r, RequestStatus to) {
        String text = switch (to) {
            case VERIFIED -> "Your request #" + r.getId() + " was verified. It is now waiting for aid.";
            case IN_TRANSIT -> "Aid for your request #" + r.getId() + " is on its way to you.";
            case DELIVERED -> "Your request #" + r.getId() + " was marked delivered. Message us here if anything is missing.";
            case REJECTED -> "Your request #" + r.getId() + " could not be verified and was rejected. Message us here if you think this is a mistake.";
            case CANCELLED -> "Your request #" + r.getId() + " was cancelled by a coordinator.";
            default -> null;
        };
        if (text != null) {
            notifyUser(r.getRequesterId(), text);
        }
    }

    public void aidSent(AidRequest r) {
        notifyUser(r.getRequesterId(), "Aid was sent for your request #" + r.getId() + ": " + r.getQuantitySent()
                + " of " + r.getQuantity() + " " + r.getCategory().name().toLowerCase() + " so far.");
    }

    public void donationConfirmed(Donation d) {
        notifyUser(d.getDonorId(), "Your donation #" + d.getId() + " was confirmed. Thank you! A coordinator will mark it received when it arrives.");
    }

    public void donationRejected(Donation d) {
        notifyUser(d.getDonorId(), "Your donation #" + d.getId() + " could not be confirmed and was declined. Message us here if you think this is a mistake.");
    }

    public void donationReceived(Donation d) {
        int q = d.getQuantityReceived() == null ? d.getQuantityAvailable() : d.getQuantityReceived();
        notifyUser(d.getDonorId(), "Thank you! Your donation #" + d.getId() + " arrived: " + q + " "
                + d.getCategory().name().toLowerCase() + " received.");
    }

    public void donationNotReceived(Donation d) {
        notifyUser(d.getDonorId(), "Your donation #" + d.getId() + " was marked as not received. Message us here if this is a mistake.");
    }

    public long unreadForUser(Long userId) {
        return messages.countByUserIdAndFromCoordinatorTrueAndReadAtIsNull(userId);
    }

    public long unreadForCoordinators() {
        return messages.countByFromCoordinatorFalseAndReadAtIsNull();
    }
}
