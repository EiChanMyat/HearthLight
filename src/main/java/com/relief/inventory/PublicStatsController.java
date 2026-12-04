package com.relief.inventory;

import com.relief.request.AidRequest;
import com.relief.request.AidRequestRepository;
import com.relief.request.RequestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Totals for the public home page. No names, addresses or contact details: only counts. Open to everyone (see SecurityConfig). */
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicStatsController {

    public record Stats(int itemsReceived, int itemsSent, int requestsDelivered, int peopleReached) {}

    private final InventoryService inventory;
    private final AidRequestRepository requests;

    @GetMapping("/stats")
    public Stats stats() {
        List<InventoryService.StockRow> rows = inventory.stock();
        int received = rows.stream().mapToInt(InventoryService.StockRow::received).sum();
        int sent = rows.stream().mapToInt(InventoryService.StockRow::sent).sum();
        List<AidRequest> delivered = requests.findByStatus(RequestStatus.DELIVERED);
        int people = delivered.stream().mapToInt(AidRequest::getPeopleAffected).sum();
        return new Stats(received, sent, delivered.size(), people);
    }
}
