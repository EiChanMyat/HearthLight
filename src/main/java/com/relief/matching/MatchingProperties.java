package com.relief.matching;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "matching")
public record MatchingProperties(
        double urgencyWeight,
        double waitingWeight,
        double distanceWeight,
        double availabilityWeight,
        double maxDistanceKm,
        double maxWaitHours) {}
