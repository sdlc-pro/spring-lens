package com.sdlcpro.springlens.model.transaction;

import com.sdlcpro.springlens.util.Preconditions;

import java.time.Instant;

/**
 * Represents a milestone in a transaction execution timeline.
 *
 * @param sequence position of the event within its transaction timeline
 * @param occurredAt time when the event occurred
 * @param elapsedNanos nanoseconds elapsed from the start of the timeline to the event
 * @param type category of the event
 * @param description human-readable description of the event
 */
public record TransactionExecutionEvent(
        int sequence,
        Instant occurredAt,
        long elapsedNanos,
        TransactionEventType type,
        String description
) {

    /**
     * Validates the required timestamp, event type, and description.
     *
     * @param sequence position assigned to the event within its transaction timeline
     * @param occurredAt time when the event occurred
     * @param elapsedNanos nanoseconds elapsed from the start of the timeline to the event
     * @param type category of the event
     * @param description human-readable description of the event
     * @throws IllegalArgumentException if {@code occurredAt} or {@code type} is null,
     *                                  or if {@code description} is null or blank
     */
    public TransactionExecutionEvent {
        Preconditions.notNull(occurredAt, "occurredAt must not be null");
        Preconditions.notNull(type, "type must not be null");
        Preconditions.hasText(description, "description must not be blank");
    }
}
