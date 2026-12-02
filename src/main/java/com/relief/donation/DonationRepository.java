package com.relief.donation;

import com.relief.request.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DonationRepository extends JpaRepository<Donation, Long> {
    List<Donation> findByCategoryAndQuantityAvailableGreaterThan(Category category, int quantity);

    List<Donation> findByDonorId(Long donorId);
}
