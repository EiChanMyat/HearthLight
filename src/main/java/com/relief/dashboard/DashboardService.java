package com.relief.dashboard;

import com.relief.donation.DonationRepository;
import com.relief.inventory.InventoryService;
import com.relief.ledger.LedgerEntry;
import com.relief.ledger.LedgerRepository;
import com.relief.request.AidRequest;
import com.relief.request.AidRequestRepository;
import com.relief.request.RequestStatus;
import com.relief.request.Situation;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

/**
 * The numbers behind the coordinator dashboard. Nothing here is stored: it is worked out from the requests, the
 * stock and the ledger each time, so it can never disagree with them. Waiting times come from the ledger
 * (the ledger records exactly when aid was sent and when a request was marked delivered).
 */
@Service
@RequiredArgsConstructor
public class DashboardService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Yangon");
    static final int DAYS = 14;

    public record Totals(int requests, int open, int delivered, int peopleReached, int peopleWaiting,
                         int itemsReceived, int itemsSent, int itemsInStock, int donations) {
    }

    /** Average waiting times in hours. A value is null when nothing has happened yet to measure. */
    public record Timing(Double hoursToFirstAid, int firstAidCount, Double hoursToDelivered, int deliveredCount) {
    }

    public record Day(String date, long count) {
    }

    public record Dashboard(Totals totals, List<InventoryService.StockRow> stock, Map<String, Long> requestsByStatus,
                            Map<String, Long> requestsBySituation, List<Day> requestsPerDay, Timing timing) {
    }

    private final AidRequestRepository requests;
    private final DonationRepository donations;
    private final InventoryService inventory;
    private final LedgerRepository ledger;

    @Transactional(readOnly = true)
    public Dashboard build() {
        return build(Instant.now());
    }

    Dashboard build(Instant now) {
        List<AidRequest> all = requests.findAll();
        List<InventoryService.StockRow> stock = inventory.stock();

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (RequestStatus s : RequestStatus.values()) byStatus.put(s.name(), 0L);
        Map<String, Long> bySituation = new LinkedHashMap<>();
        for (Situation s : Situation.values()) bySituation.put(s.name(), 0L);

        int open = 0, delivered = 0, reached = 0, waiting = 0;
        for (AidRequest r : all) {
            byStatus.merge(r.getStatus().name(), 1L, Long::sum);
            bySituation.merge((r.getSituation() == null ? Situation.OTHER : r.getSituation()).name(), 1L, Long::sum);
            switch (r.getStatus()) {
                case DELIVERED -> {
                    delivered++;
                    reached += r.getPeopleAffected();
                }
                case REJECTED, CANCELLED -> {
                }
                default -> {
                    open++;
                    if (r.getStatus() == RequestStatus.SUBMITTED || r.getStatus() == RequestStatus.VERIFIED) {
                        waiting += r.getPeopleAffected();
                    }
                }
            }
        }

        Totals totals = new Totals(all.size(), open, delivered, reached, waiting,
                stock.stream().mapToInt(InventoryService.StockRow::received).sum(),
                stock.stream().mapToInt(InventoryService.StockRow::sent).sum(),
                stock.stream().mapToInt(InventoryService.StockRow::inStock).sum(),
                (int) donations.count());

        return new Dashboard(totals, stock, byStatus, bySituation, perDay(all, now), timing(all));
    }

    /** New requests per day for the last two weeks, oldest first, days with none included. */
    private List<Day> perDay(List<AidRequest> all, Instant now) {
        LocalDate today = now.atZone(ZONE).toLocalDate();
        Map<LocalDate, Long> counts = new LinkedHashMap<>();
        for (int i = DAYS - 1; i >= 0; i--) counts.put(today.minusDays(i), 0L);
        for (AidRequest r : all) {
            if (r.getCreatedAt() == null) continue;
            counts.computeIfPresent(r.getCreatedAt().atZone(ZONE).toLocalDate(), (d, n) -> n + 1);
        }
        List<Day> out = new ArrayList<>();
        counts.forEach((d, n) -> out.add(new Day(d.toString(), n)));
        return out;
    }

    /** Request created -> first aid sent, and request created -> marked delivered, averaged over the requests that got there. */
    private Timing timing(List<AidRequest> all) {
        Map<Long, Instant> created = new HashMap<>();
        for (AidRequest r : all) {
            if (r.getCreatedAt() != null) created.put(r.getId(), r.getCreatedAt());
        }
        Map<Long, Instant> firstAid = new HashMap<>();
        Map<Long, Instant> deliveredAt = new HashMap<>();
        for (LedgerEntry e : ledger.findAllByOrderByIdAsc()) { // oldest first, so putIfAbsent keeps the first time
            if (e.getRefId() == null || e.getCreatedAt() == null) continue;
            if ("AID_SENT".equals(e.getType())) {
                firstAid.putIfAbsent(e.getRefId(), e.getCreatedAt());
            } else if ("REQUEST_STATUS".equals(e.getType()) && e.getPayload() != null && e.getPayload().contains("\"to\":\"DELIVERED\"")) {
                deliveredAt.putIfAbsent(e.getRefId(), e.getCreatedAt());
            }
        }
        double[] aid = average(created, firstAid);
        double[] done = average(created, deliveredAt);
        return new Timing(aid[1] == 0 ? null : aid[0], (int) aid[1], done[1] == 0 ? null : done[0], (int) done[1]);
    }

    /** { average hours, how many pairs } */
    private static double[] average(Map<Long, Instant> from, Map<Long, Instant> to) {
        double total = 0;
        int n = 0;
        for (Map.Entry<Long, Instant> e : to.entrySet()) {
            Instant start = from.get(e.getKey());
            if (start == null || e.getValue().isBefore(start)) continue;
            total += Duration.between(start, e.getValue()).toMinutes() / 60.0;
            n++;
        }
        return new double[]{n == 0 ? 0 : Math.round(total / n * 10) / 10.0, n};
    }
}
