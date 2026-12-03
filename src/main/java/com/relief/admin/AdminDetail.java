package com.relief.admin;

import com.relief.matching.Allocation;

import java.time.Instant;
import java.util.List;

/** Everything a coordinator sees when opening one request or donation. */
public record AdminDetail(String kind, Object item, Contact contact, Signals signals,
                          List<ContactNote> notes, List<Allocation> allocations) {

    /** How to reach the person behind the request or donation. Only coordinators can load this. */
    public record Contact(Long userId, String name, String phone, String email) {
    }

    /** Plain facts that help a coordinator judge whether a request or donation is genuine. */
    public record Signals(Instant accountCreatedAt, int requestsTotal, int requestsDelivered,
                          int requestsCancelled, int requestsRejected, int donationsTotal,
                          long accountsWithSamePhone) {
    }
}
