package com.fixmycity.issue;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IssueSlaPolicyTest {
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void assignsCalendarHourTargetsByPriority() {
        assertEquals(Duration.ofHours(4), IssueSlaPolicy.targetFor(IssuePriority.URGENT));
        assertEquals(Duration.ofHours(24), IssueSlaPolicy.targetFor(IssuePriority.HIGH));
        assertEquals(Duration.ofHours(72), IssueSlaPolicy.targetFor(IssuePriority.MEDIUM));
        assertEquals(Duration.ofHours(168), IssueSlaPolicy.targetFor(IssuePriority.LOW));
    }

    @Test
    void calculatesDeadlineFromCreationTime() {
        assertEquals(Instant.parse("2026-01-04T00:00:00Z"),
                IssueSlaPolicy.dueAt(IssuePriority.MEDIUM, CREATED_AT));
    }

    @Test
    void issueIsNotBreachedBeforeDeadline() {
        assertFalse(IssueSlaPolicy.isBreached(IssuePriority.URGENT, CREATED_AT,
                IssueStatus.IN_PROGRESS, CREATED_AT.plus(Duration.ofHours(3))));
    }

    @Test
    void issueIsBreachedAtDeadline() {
        assertTrue(IssueSlaPolicy.isBreached(IssuePriority.HIGH, CREATED_AT,
                IssueStatus.ASSIGNED, CREATED_AT.plus(Duration.ofHours(24))));
    }

    @Test
    void completedIssuesDoNotRemainBreached() {
        Instant afterDeadline = CREATED_AT.plus(Duration.ofDays(10));
        assertFalse(IssueSlaPolicy.isBreached(IssuePriority.URGENT, CREATED_AT,
                IssueStatus.RESOLVED, afterDeadline));
        assertFalse(IssueSlaPolicy.isBreached(IssuePriority.URGENT, CREATED_AT,
                IssueStatus.REJECTED, afterDeadline));
    }

    @Test
    void rejectsMissingInputs() {
        assertThrows(NullPointerException.class, () -> IssueSlaPolicy.targetFor(null));
        assertThrows(NullPointerException.class, () -> IssueSlaPolicy.dueAt(IssuePriority.LOW, null));
    }
}
