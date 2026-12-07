package com.relief.dashboard;

import com.relief.donation.DonationRepository;
import com.relief.inventory.InventoryService;
import com.relief.ledger.LedgerEntry;
import com.relief.ledger.LedgerRepository;
import com.relief.request.AidRequest;
import com.relief.request.AidRequestRepository;
import com.relief.request.Category;
import com.relief.request.RequestStatus;
import com.relief.request.Situation;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DashboardServiceTest {
    private static final Instant T0 = Instant.parse("2026-12-04T00:00:00Z");

    private AidRequest request(long id, RequestStatus status, Situation situation, int people, Instant created) {
        AidRequest r = new AidRequest();
        r.setId(id);
        r.setStatus(status);
        r.setSituation(situation);
        r.setPeopleAffected(people);
        r.setCategory(Category.FOOD);
        r.setCreatedAt(created);
        return r;
    }

    private LedgerEntry entry(String type, long refId, String payload, Instant at) {
        LedgerEntry e = new LedgerEntry();
        e.setType(type);
        e.setRefId(refId);
        e.setPayload(payload);
        e.setCreatedAt(at);
        return e;
    }

    @Test
    void countsPeopleAndWaitingTimesFromTheRequestsAndTheLedger() {
        AidRequestRepository requests = mock(AidRequestRepository.class);
        DonationRepository donations = mock(DonationRepository.class);
        InventoryService inventory = mock(InventoryService.class);
        LedgerRepository ledger = mock(LedgerRepository.class);

        when(requests.findAll()).thenReturn(List.of(
                request(1, RequestStatus.DELIVERED, Situation.FLOOD, 5, T0),
                request(2, RequestStatus.VERIFIED, Situation.FLOOD, 3, T0),
                request(3, RequestStatus.CANCELLED, Situation.FIRE, 2, T0)));
        when(inventory.stock()).thenReturn(List.of(new InventoryService.StockRow(Category.FOOD, 0, 100, 40, 60)));
        when(donations.count()).thenReturn(4L);
        when(ledger.findAllByOrderByIdAsc()).thenReturn(List.of(
                entry("AID_SENT", 1, "{}", T0.plusSeconds(2 * 3600)),
                entry("AID_SENT", 1, "{}", T0.plusSeconds(9 * 3600)), // a later shipment must not move the first time
                entry("REQUEST_STATUS", 1, "{\"from\":\"IN_TRANSIT\",\"to\":\"DELIVERED\"}", T0.plusSeconds(10 * 3600)),
                entry("REQUEST_STATUS", 2, "{\"from\":\"SUBMITTED\",\"to\":\"VERIFIED\"}", T0.plusSeconds(3600))));

        DashboardService.Dashboard d = new DashboardService(requests, donations, inventory, ledger).build(T0.plusSeconds(3600));

        assertEquals(3, d.totals().requests());
        assertEquals(1, d.totals().open());
        assertEquals(1, d.totals().delivered());
        assertEquals(5, d.totals().peopleReached());
        assertEquals(3, d.totals().peopleWaiting());
        assertEquals(60, d.totals().itemsInStock());
        assertEquals(4, d.totals().donations());
        assertEquals(2L, d.requestsBySituation().get("FLOOD"));
        assertEquals(1L, d.requestsByStatus().get("CANCELLED"));
        assertEquals(2.0, d.timing().hoursToFirstAid());
        assertEquals(10.0, d.timing().hoursToDelivered());
        assertEquals(DashboardService.DAYS, d.requestsPerDay().size());
        assertEquals(3L, d.requestsPerDay().get(DashboardService.DAYS - 1).count());
    }

    @Test
    void waitingTimesAreEmptyBeforeAnythingHappened() {
        AidRequestRepository requests = mock(AidRequestRepository.class);
        InventoryService inventory = mock(InventoryService.class);
        LedgerRepository ledger = mock(LedgerRepository.class);
        when(requests.findAll()).thenReturn(List.of());
        when(inventory.stock()).thenReturn(List.of());
        when(ledger.findAllByOrderByIdAsc()).thenReturn(List.of());

        DashboardService.Dashboard d = new DashboardService(requests, mock(DonationRepository.class), inventory, ledger).build(T0);

        assertNull(d.timing().hoursToFirstAid());
        assertNull(d.timing().hoursToDelivered());
        assertEquals(0, d.totals().requests());
    }
}
