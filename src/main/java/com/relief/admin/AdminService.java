package com.relief.admin;

import com.relief.auth.AppUser;
import com.relief.auth.AppUserRepository;
import com.relief.donation.Donation;
import com.relief.donation.DonationRepository;
import com.relief.inventory.Shipment;
import com.relief.inventory.ShipmentRepository;
import com.relief.request.AidRequest;
import com.relief.request.AidRequestRepository;
import com.relief.request.RequestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Coordinator-only views: full details with contact information, and the notes from contacting people. */
@Service
@RequiredArgsConstructor
public class AdminService {
    public static final String REQUEST = "REQUEST";
    public static final String DONATION = "DONATION";

    private final AidRequestRepository requests;
    private final DonationRepository donations;
    private final AppUserRepository users;
    private final ShipmentRepository shipments;
    private final ContactNoteRepository notes;

    @Transactional(readOnly = true)
    public AdminDetail requestDetail(Long id) {
        AidRequest r = requests.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request " + id + " was not found."));
        return build(REQUEST, id, r, r.getRequesterId(), shipments.findByRequestId(id));
    }

    @Transactional(readOnly = true)
    public AdminDetail donationDetail(Long id) {
        Donation d = donations.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Donation " + id + " was not found."));
        return build(DONATION, id, d, d.getDonorId(), List.of()); // donations go into shared stock, so they have no shipments of their own
    }

    @Transactional
    public ContactNote addNote(String kind, Long id, ContactNote.Outcome outcome, String text, Long authorId) {
        boolean exists = REQUEST.equals(kind) ? requests.existsById(id) : donations.existsById(id);
        if (!exists) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nothing was found with id " + id + ".");
        }
        AppUser author = users.findById(authorId).orElse(null);
        ContactNote n = new ContactNote();
        n.setTargetType(kind);
        n.setTargetId(id);
        n.setOutcome(outcome);
        n.setNote(text == null || text.isBlank() ? null : text.trim());
        n.setAuthorId(authorId);
        n.setAuthorName(author == null ? "Coordinator" : author.getName());
        return notes.save(n);
    }

    private AdminDetail build(String kind, Long id, Object item, Long userId, List<Shipment> sent) {
        AppUser person = userId == null ? null : users.findById(userId).orElse(null);
        AdminDetail.Contact contact = person == null
                ? new AdminDetail.Contact(userId, null, null, null)
                : new AdminDetail.Contact(person.getId(), person.getName(), person.getPhone(), person.getEmail());
        return new AdminDetail(kind, item, contact, signals(person),
                notes.findByTargetTypeAndTargetIdOrderByIdDesc(kind, id), sent);
    }

    private AdminDetail.Signals signals(AppUser person) {
        if (person == null) {
            return null;
        }
        List<AidRequest> mine = requests.findByRequesterId(person.getId());
        boolean hasPhone = person.getPhone() != null && !person.getPhone().isBlank();
        long samePhone = hasPhone ? users.countByPhoneAndIdNot(person.getPhone(), person.getId()) : 0L;
        return new AdminDetail.Signals(person.getCreatedAt(), mine.size(),
                count(mine, RequestStatus.DELIVERED), count(mine, RequestStatus.CANCELLED),
                count(mine, RequestStatus.REJECTED), donations.findByDonorId(person.getId()).size(), samePhone);
    }

    private static int count(List<AidRequest> list, RequestStatus status) {
        int n = 0;
        for (AidRequest r : list) {
            if (r.getStatus() == status) {
                n++;
            }
        }
        return n;
    }
}
