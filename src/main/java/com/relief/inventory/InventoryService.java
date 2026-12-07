package com.relief.inventory;

import com.relief.donation.Donation;
import com.relief.donation.DonationRepository;
import com.relief.donation.DonationStatus;
import com.relief.ledger.LedgerService;
import com.relief.request.AidRequest;
import com.relief.request.AidRequestRepository;
import com.relief.request.AidRequestService;
import com.relief.request.Category;
import com.relief.request.RequestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * The shared stock. Donations are offered by donors, a coordinator checks they are real and confirms them, then confirms they arrived (stock goes up),
 * and sending aid to a verified request takes items out (stock goes down). Every change is written to the ledger.
 * Stock is pooled by category: it is worked out from received donations minus shipments, never typed in by hand.
 */
@Service
@RequiredArgsConstructor
public class InventoryService {

    /** incoming = offered or confirmed but not yet arrived; received and sent are running totals; inStock = received - sent. */
    public record StockRow(Category category, int incoming, int received, int sent, int inStock) {}

    private static final int MAX_QUANTITY = 1_000_000;

    private final DonationRepository donations;
    private final ShipmentRepository shipments;
    private final AidRequestRepository requests;
    private final AidRequestService requestService;
    private final LedgerService ledger;

    @Transactional(readOnly = true)
    public List<StockRow> stock() {
        List<Donation> allDonations = donations.findAll();
        List<Shipment> allShipments = shipments.findAll();
        List<StockRow> rows = new ArrayList<>();
        for (Category c : Category.values()) {
            int incoming = 0;
            int received = 0;
            int sent = 0;
            for (Donation d : allDonations) {
                if (d.getCategory() != c) continue;
                if (d.getStatus() == null || d.getStatus() == DonationStatus.OFFERED || d.getStatus() == DonationStatus.CONFIRMED) {
                    incoming += d.getQuantityAvailable();
                } else if (d.getStatus() == DonationStatus.RECEIVED && d.getQuantityReceived() != null) {
                    received += d.getQuantityReceived();
                }
            }
            for (Shipment s : allShipments) {
                if (s.getCategory() == c) sent += s.getQuantity();
            }
            rows.add(new StockRow(c, incoming, received, sent, received - sent));
        }
        return rows;
    }

    private int inStock(Category c) {
        return stock().stream().filter(r -> r.category() == c).mapToInt(StockRow::inStock).findFirst().orElse(0);
    }

    /** A coordinator checked that the donation is real (for example by phone). The goods can only be received after this. */
    @Transactional
    public Donation confirm(Long donationId) {
        Donation d = donations.findById(donationId)
                .orElseThrow(() -> new NoSuchElementException("Donation " + donationId + " was not found."));
        if (!isOffered(d)) {
            throw new IllegalStateException("Donation " + d.getId() + " is already marked as " + label(d) + ".");
        }
        d.setStatus(DonationStatus.CONFIRMED);
        donations.save(d);
        ledger.append("DONATION_CONFIRMED", d.getId(), BigDecimal.ZERO,
                "{\"category\":\"" + d.getCategory() + "\",\"offered\":" + d.getQuantityAvailable() + "}");
        return d;
    }

    /** The donation looks fake or cannot go ahead. Nothing enters stock. Allowed before the goods arrive. */
    @Transactional
    public Donation reject(Long donationId) {
        Donation d = donations.findById(donationId)
                .orElseThrow(() -> new NoSuchElementException("Donation " + donationId + " was not found."));
        if (!isOffered(d) && d.getStatus() != DonationStatus.CONFIRMED) {
            throw new IllegalStateException("Donation " + d.getId() + " is already marked as " + label(d) + ".");
        }
        d.setStatus(DonationStatus.REJECTED);
        donations.save(d);
        ledger.append("DONATION_REJECTED", d.getId(), BigDecimal.ZERO,
                "{\"category\":\"" + d.getCategory() + "\",\"offered\":" + d.getQuantityAvailable() + "}");
        return d;
    }

    /** The coordinator confirms the goods arrived. quantity is what really arrived (null = as offered). */
    @Transactional
    public Donation receive(Long donationId, Integer quantity) {
        Donation d = donations.findById(donationId)
                .orElseThrow(() -> new NoSuchElementException("Donation " + donationId + " was not found."));
        requireConfirmed(d);
        int q = quantity == null ? d.getQuantityAvailable() : quantity;
        if (q < 1) throw new IllegalStateException("Enter how many items arrived (at least 1).");
        if (q > MAX_QUANTITY) throw new IllegalStateException("That number is too large. Please check it.");
        d.setStatus(DonationStatus.RECEIVED);
        d.setQuantityReceived(q);
        d.setReceivedAt(Instant.now());
        donations.save(d);
        ledger.append("STOCK_RECEIVED", d.getId(), BigDecimal.valueOf(q),
                "{\"category\":\"" + d.getCategory() + "\",\"offered\":" + d.getQuantityAvailable() + ",\"received\":" + q + "}");
        return d;
    }

    /** The donor never brought it. Nothing enters stock. */
    @Transactional
    public Donation markNotReceived(Long donationId) {
        Donation d = donations.findById(donationId)
                .orElseThrow(() -> new NoSuchElementException("Donation " + donationId + " was not found."));
        requireConfirmed(d);
        d.setStatus(DonationStatus.NOT_RECEIVED);
        donations.save(d);
        ledger.append("DONATION_NOT_RECEIVED", d.getId(), BigDecimal.ZERO,
                "{\"category\":\"" + d.getCategory() + "\",\"offered\":" + d.getQuantityAvailable() + "}");
        return d;
    }

    private static boolean isOffered(Donation d) {
        return d.getStatus() == null || d.getStatus() == DonationStatus.OFFERED; // older rows have no status
    }

    private static String label(Donation d) {
        return (d.getStatus() == null ? DonationStatus.OFFERED : d.getStatus()).name().toLowerCase().replace('_', ' ');
    }

    /** Goods are only received (or marked as not received) for a donation a coordinator has confirmed is real. */
    private static void requireConfirmed(Donation d) {
        if (isOffered(d)) {
            throw new IllegalStateException("Confirm that donation " + d.getId() + " is real before marking it received.");
        }
        if (d.getStatus() != DonationStatus.CONFIRMED) {
            throw new IllegalStateException("Donation " + d.getId() + " is already marked as " + label(d) + ".");
        }
    }

    /**
     * Sends items from stock to a verified request. The amount may be less than requested (people often ask for more
     * than they need). If it is less and complete is false, the request stays VERIFIED so more can be sent later.
     * The request becomes MATCHED when the rest is no longer needed.
     */
    @Transactional
    public AidRequest send(Long requestId, Integer quantity, boolean complete, Long coordinatorId) {
        AidRequest r = requests.findById(requestId)
                .orElseThrow(() -> new NoSuchElementException("Request " + requestId + " was not found."));
        if (r.getStatus() != RequestStatus.VERIFIED) {
            throw new IllegalStateException("Aid can only be sent for a verified request. This one is "
                    + r.getStatus().name().toLowerCase().replace('_', ' ') + ".");
        }
        int remaining = r.getQuantity() - r.getQuantitySent();
        int q = quantity == null ? remaining : quantity;
        if (q < 1) throw new IllegalStateException("Enter how many to send (at least 1).");
        if (q > remaining) {
            throw new IllegalStateException("This request needs only " + remaining + " more. Enter " + remaining + " or fewer.");
        }
        int stock = inStock(r.getCategory());
        if (q > stock) {
            throw new IllegalStateException("Only " + stock + " in stock. Enter " + stock + " or fewer, or wait for more donations.");
        }

        Shipment s = new Shipment();
        s.setRequestId(requestId);
        s.setCategory(r.getCategory());
        s.setQuantity(q);
        s.setSentBy(coordinatorId);
        shipments.save(s);

        r.setQuantitySent(r.getQuantitySent() + q);
        requests.save(r);
        ledger.append("AID_SENT", requestId, BigDecimal.valueOf(q),
                "{\"category\":\"" + r.getCategory() + "\",\"sent\":" + q + ",\"sentTotal\":" + r.getQuantitySent()
                        + ",\"requested\":" + r.getQuantity() + "}");

        if (complete || q == remaining) {
            return requestService.changeStatus(requestId, RequestStatus.MATCHED);
        }
        return r;
    }

    /** A request was cancelled (or sent back to VERIFIED): whatever was sent for it goes back into stock. */
    @Transactional
    public void returnStock(Long requestId) {
        List<Shipment> list = shipments.findByRequestId(requestId);
        int net = list.stream().mapToInt(Shipment::getQuantity).sum();
        if (net <= 0) return;
        Category category = list.get(0).getCategory();

        Shipment back = new Shipment();
        back.setRequestId(requestId);
        back.setCategory(category);
        back.setQuantity(-net);
        shipments.save(back);

        requests.findById(requestId).ifPresent(r -> {
            r.setQuantitySent(0);
            requests.save(r);
        });
        ledger.append("STOCK_RETURNED", requestId, BigDecimal.valueOf(net),
                "{\"category\":\"" + category + "\",\"returned\":" + net + "}");
    }
}
