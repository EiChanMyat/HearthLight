package com.relief.request;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AidRequestRepository extends JpaRepository<AidRequest, Long> {
    List<AidRequest> findByStatus(RequestStatus status);

    List<AidRequest> findByRequesterId(Long requesterId);
}
