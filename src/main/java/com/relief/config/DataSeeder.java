package com.relief.config;

import com.relief.donation.Donation;
import com.relief.donation.DonationRepository;
import com.relief.donation.DonationService;
import com.relief.inventory.InventoryService;
import com.relief.request.AidRequest;
import com.relief.request.AidRequestService;
import com.relief.request.Category;
import com.relief.request.Situation;
import com.relief.request.RequestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Loads a small fake disaster around Yangon so the map is not empty on first run. */
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {
    private final DonationRepository donationRepo;
    private final DonationService donationService;
    private final AidRequestService requestService;
    private final InventoryService inventory;

    @Override
    public void run(String... args) {
        if (donationRepo.count() > 0) return;

        // Five donations have arrived (they are in stock). The last one is still on its way, so the Receive step can be tried.
        donation(Category.FOOD, 200, 16.8700, 96.1500, true);
        donation(Category.FOOD, 40, 16.7800, 96.2000, true);
        donation(Category.WATER, 500, 16.8400, 96.1100, true);
        donation(Category.MEDICINE, 60, 16.9000, 96.1800, true);
        donation(Category.SHELTER, 25, 16.8100, 96.1300, true);
        donation(Category.CLOTHING, 30, 16.8100, 96.1300, false);

        verified(Category.FOOD, 80, 5, Situation.FLOOD, 20, 16.8500, 96.1600);
        verified(Category.WATER, 150, 4, Situation.FLOOD, 35, 16.8300, 96.1200);
        verified(Category.MEDICINE, 30, 5, Situation.EARTHQUAKE, 6, 16.8900, 96.1900);
        verified(Category.SHELTER, 10, 3, Situation.FIRE, 4, 16.8000, 96.1400);
        pending(Category.FOOD, 50, 2, Situation.ONGOING_HARDSHIP, 5, 16.7700, 96.2100);
    }

    private void donation(Category c, int qty, double lat, double lng, boolean arrived) {
        Donation d = new Donation();
        d.setCategory(c);
        d.setQuantityAvailable(qty);
        d.setLat(lat);
        d.setLng(lng);
        Donation saved = donationService.create(d);
        if (arrived) inventory.receive(saved.getId(), qty);
    }

    private AidRequest pending(Category c, int qty, int urgency, Situation s, int people, double lat, double lng) {
        AidRequest r = new AidRequest();
        r.setCategory(c);
        r.setQuantity(qty);
        r.setUrgency(urgency);
        r.setSituation(s);
        r.setPeopleAffected(people);
        r.setLat(lat);
        r.setLng(lng);
        return requestService.create(r);
    }

    private void verified(Category c, int qty, int urgency, Situation s, int people, double lat, double lng) {
        AidRequest r = pending(c, qty, urgency, s, people, lat, lng);
        requestService.changeStatus(r.getId(), RequestStatus.VERIFIED);
    }
}
