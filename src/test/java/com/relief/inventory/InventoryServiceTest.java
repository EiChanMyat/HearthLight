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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class InventoryServiceTest {
    private final List<Donation> donationStore = new ArrayList<>();
    private final List<Shipment> shipmentStore = new ArrayList<>();
    private final List<AidRequest> requestStore = new ArrayList<>();
    private DonationRepository donations;
    private AidRequestService requestService;
    private LedgerService ledger;
    private InventoryService service;

    @BeforeEach
    void setUp() {
        donations = mock(DonationRepository.class);
        ShipmentRepository shipments = mock(ShipmentRepository.class);
        AidRequestRepository requests = mock(AidRequestRepository.class);
        requestService = mock(AidRequestService.class);
        ledger = mock(LedgerService.class);

        when(donations.findAll()).thenAnswer(inv -> new ArrayList<>(donationStore));
        when(donations.findById(any())).thenAnswer(inv ->
                donationStore.stream().filter(d -> d.getId().equals(inv.getArgument(0))).findFirst());
        when(donations.save(any())).thenAnswer(inv -> inv.getArgument(0));

        when(shipments.findAll()).thenAnswer(inv -> new ArrayList<>(shipmentStore));
        when(shipments.findByRequestId(any())).thenAnswer(inv ->
                shipmentStore.stream().filter(s -> s.getRequestId().equals(inv.getArgument(0))).toList());
        when(shipments.save(any())).thenAnswer(inv -> {
            Shipment s = inv.getArgument(0);
            shipmentStore.add(s);
            return s;
        });

        when(requests.findById(any())).thenAnswer(inv ->
                requestStore.stream().filter(r -> r.getId().equals(inv.getArgument(0))).findFirst());
        when(requests.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(requestService.changeStatus(any(), any())).thenAnswer(inv -> {
            AidRequest r = requestStore.stream().filter(x -> x.getId().equals(inv.getArgument(0))).findFirst().orElseThrow();
            r.setStatus(inv.getArgument(1));
            return r;
        });

        service = new InventoryService(donations, shipments, requests, requestService, ledger);
    }

    /** A donation a coordinator has already confirmed is real, so its goods can be received. */
    private Donation donation(long id, Category c, int qty) {
        Donation d = offered(id, c, qty);
        d.setStatus(DonationStatus.CONFIRMED);
        return d;
    }

    /** A donation nobody has checked yet. */
    private Donation offered(long id, Category c, int qty) {
        Donation d = new Donation();
        d.setId(id);
        d.setCategory(c);
        d.setQuantityAvailable(qty);
        d.setStatus(DonationStatus.OFFERED);
        donationStore.add(d);
        return d;
    }

    private AidRequest request(long id, Category c, int qty) {
        AidRequest r = new AidRequest();
        r.setId(id);
        r.setCategory(c);
        r.setQuantity(qty);
        r.setStatus(RequestStatus.VERIFIED);
        requestStore.add(r);
        return r;
    }

    private int stockOf(Category c) {
        return service.stock().stream().filter(r -> r.category() == c).findFirst().orElseThrow().inStock();
    }

    @Test
    void offeredDonationIsNotStockUntilReceived() {
        donation(1, Category.WATER, 25);
        assertEquals(0, stockOf(Category.WATER));
        assertEquals(25, service.stock().stream().filter(r -> r.category() == Category.WATER).findFirst().orElseThrow().incoming());
        service.receive(1L, null);
        assertEquals(25, stockOf(Category.WATER));
    }

    @Test
    void receivingRecordsWhatReallyArrivedAndWritesLedger() {
        Donation d = donation(1, Category.FOOD, 100);
        service.receive(1L, 90);
        assertEquals(DonationStatus.RECEIVED, d.getStatus());
        assertEquals(90, stockOf(Category.FOOD));
        verify(ledger).append(eq("STOCK_RECEIVED"), eq(1L), eq(BigDecimal.valueOf(90)), any());
    }

    @Test
    void aDonationCannotBeReceivedTwice() {
        donation(1, Category.FOOD, 10);
        service.receive(1L, null);
        assertThrows(IllegalStateException.class, () -> service.receive(1L, null));
    }

    @Test
    void goodsCannotBeReceivedUntilTheDonationIsConfirmedAsReal() {
        offered(1, Category.FOOD, 10);
        assertThrows(IllegalStateException.class, () -> service.receive(1L, null));
        assertThrows(IllegalStateException.class, () -> service.markNotReceived(1L));
        assertEquals(0, stockOf(Category.FOOD));

        Donation d = service.confirm(1L);
        assertEquals(DonationStatus.CONFIRMED, d.getStatus());
        verify(ledger).append(eq("DONATION_CONFIRMED"), eq(1L), eq(BigDecimal.ZERO), any());
        assertEquals(0, stockOf(Category.FOOD)); // confirmed is still only a promise
        assertEquals(10, service.stock().stream().filter(r -> r.category() == Category.FOOD).findFirst().orElseThrow().incoming());

        service.receive(1L, null);
        assertEquals(10, stockOf(Category.FOOD));
    }

    @Test
    void aRejectedDonationNeverEntersStockAndCannotBeReceived() {
        offered(1, Category.WATER, 40);
        Donation d = service.reject(1L);
        assertEquals(DonationStatus.REJECTED, d.getStatus());
        verify(ledger).append(eq("DONATION_REJECTED"), eq(1L), eq(BigDecimal.ZERO), any());
        assertThrows(IllegalStateException.class, () -> service.receive(1L, null));
        assertThrows(IllegalStateException.class, () -> service.confirm(1L));
        assertEquals(0, stockOf(Category.WATER));
        assertEquals(0, service.stock().stream().filter(r -> r.category() == Category.WATER).findFirst().orElseThrow().incoming());
    }

    @Test
    void aConfirmedDonationCanStillBeRejectedBeforeItArrivesButNotAfter() {
        donation(1, Category.FOOD, 10);
        service.reject(1L);
        donation(2, Category.FOOD, 10);
        service.receive(2L, null);
        assertThrows(IllegalStateException.class, () -> service.reject(2L));
        assertThrows(IllegalStateException.class, () -> service.confirm(2L));
    }

    @Test
    void sendingTakesItemsOutOfStockAndWritesLedger() {
        donation(1, Category.CLOTHING, 100);
        service.receive(1L, null);
        request(7, Category.CLOTHING, 80);
        service.send(7L, 80, true, 1L);
        assertEquals(20, stockOf(Category.CLOTHING));
        verify(ledger).append(eq("AID_SENT"), eq(7L), eq(BigDecimal.valueOf(80)), any());
    }

    @Test
    void cannotSendMoreThanIsInStock() {
        donation(1, Category.WATER, 10);
        service.receive(1L, null);
        request(7, Category.WATER, 25);
        assertThrows(IllegalStateException.class, () -> service.send(7L, 25, true, 1L));
        assertEquals(10, stockOf(Category.WATER));
    }

    @Test
    void cannotSendMoreThanTheRequestNeeds() {
        donation(1, Category.WATER, 100);
        service.receive(1L, null);
        request(7, Category.WATER, 25);
        assertThrows(IllegalStateException.class, () -> service.send(7L, 26, true, 1L));
    }

    @Test
    void sendingLessThanRequestedWhenCompleteMarksRequestMatched() {
        donation(1, Category.CLOTHING, 100);
        service.receive(1L, null);
        AidRequest r = request(7, Category.CLOTHING, 80); // asked for more than they need
        service.send(7L, 50, true, 1L);
        assertEquals(RequestStatus.MATCHED, r.getStatus());
        assertEquals(50, stockOf(Category.CLOTHING));
    }

    @Test
    void partialShipmentKeepsRequestVerifiedAndLaterShipmentCompletesIt() {
        donation(1, Category.FOOD, 100);
        service.receive(1L, null);
        AidRequest r = request(7, Category.FOOD, 80);
        service.send(7L, 30, false, 1L);
        assertEquals(RequestStatus.VERIFIED, r.getStatus());
        assertEquals(30, r.getQuantitySent());
        service.send(7L, 50, false, 1L); // the rest: completes by itself
        assertEquals(RequestStatus.MATCHED, r.getStatus());
        assertEquals(20, stockOf(Category.FOOD));
    }

    @Test
    void returningStockPutsSentItemsBack() {
        donation(1, Category.FOOD, 100);
        service.receive(1L, null);
        AidRequest r = request(7, Category.FOOD, 40);
        service.send(7L, 40, true, 1L);
        assertEquals(60, stockOf(Category.FOOD));
        service.returnStock(7L);
        assertEquals(100, stockOf(Category.FOOD));
        assertEquals(0, r.getQuantitySent());
        verify(ledger).append(eq("STOCK_RETURNED"), eq(7L), eq(BigDecimal.valueOf(40)), any());
    }

    @Test
    void aDonationThatNeverArrivedAddsNothing() {
        donation(1, Category.FOOD, 50);
        service.markNotReceived(1L);
        assertEquals(0, stockOf(Category.FOOD));
    }
}
