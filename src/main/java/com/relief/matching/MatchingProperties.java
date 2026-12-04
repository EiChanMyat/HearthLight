package com.relief.matching;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Weights for the priority queue (how soon a verified request should be handled). */
@ConfigurationProperties(prefix = "matching")
public record MatchingProperties(
        double urgencyWeight,
        double waitingWeight,
        double maxWaitHours,
        double peopleWeight,
        double maxPeople) {}
