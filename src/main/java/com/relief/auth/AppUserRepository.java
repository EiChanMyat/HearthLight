package com.relief.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    /** How many OTHER accounts use the same phone number (a warning sign for coordinators). */
    long countByPhoneAndIdNot(String phone, Long id);
}
