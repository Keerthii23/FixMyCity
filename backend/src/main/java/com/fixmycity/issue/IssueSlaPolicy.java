package com.fixmycity.issue;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Defines the initial calendar-hour resolution targets for civic issue priorities.
 * Targets are measured from the issue creation timestamp.
 */
public final class IssueSlaPolicy {
    private IssueSlaPolicy() {
    }

    public static Duration targetFor(IssuePriority priority) {
        Objects.requireNonNull(priority, "priority must not be null");
        return switch (priority) {
            case URGENT -> Duration.ofHours(4);
            case HIGH -> Duration.ofHours(24);
            case MEDIUM -> Duration.ofHours(72);
            case LOW -> Duration.ofHours(168);
        };
    }

    public static Instant dueAt(IssuePriority priority, Instant createdAt) {
        return Objects.requireNonNull(createdAt, "createdAt must not be null")
                .plus(targetFor(priority));
    }

    public static boolean isBreached(IssuePriority priority, Instant createdAt,
                                     IssueStatus status, Instant evaluatedAt) {
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(evaluatedAt, "evaluatedAt must not be null");
        if (status == IssueStatus.RESOLVED || status == IssueStatus.REJECTED) {
            return false;
        }
        return !evaluatedAt.isBefore(dueAt(priority, createdAt));
    }
}
