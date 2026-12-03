package com.relief.admin;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContactNoteRepository extends JpaRepository<ContactNote, Long> {
    /** Newest first. */
    List<ContactNote> findByTargetTypeAndTargetIdOrderByIdDesc(String targetType, Long targetId);
}
