package com.sdlcpro.springlens.model.transaction;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class TransactionExecutionEventTest {

    private static final Instant OCCURRED_AT = Instant.parse("2026-12-10T10:00:00Z");

    @Test
    void shouldCreateEventWithAllComponents() {
        var event = new TransactionExecutionEvent(
                2, OCCURRED_AT, 2_000L, TransactionEventType.EXECUTED_SQL, "SQL execution completed"
        );

        assertThat(event.sequence()).isEqualTo(2);
        assertThat(event.occurredAt()).isEqualTo(OCCURRED_AT);
        assertThat(event.elapsedNanos()).isEqualTo(2_000L);
        assertThat(event.type()).isEqualTo(TransactionEventType.EXECUTED_SQL);
        assertThat(event.description()).isEqualTo("SQL execution completed");
    }

    @Test
    void shouldAcceptEventAtStartOfTimeline() {
        var event = new TransactionExecutionEvent(
                0, OCCURRED_AT, 0L, TransactionEventType.TRANSACTION_STARTED, "Transaction started"
        );

        assertThat(event.sequence()).isZero();
        assertThat(event.elapsedNanos()).isZero();
    }

    @Test
    void shouldAcceptUnknownEventType() {
        var event = new TransactionExecutionEvent(
                1, OCCURRED_AT, 1_000L, TransactionEventType.UNKNOWN, "Unknown event"
        );

        assertThat(event.type()).isEqualTo(TransactionEventType.UNKNOWN);
    }

    @Test
    void shouldRejectNullOccurredAt() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TransactionExecutionEvent(
                        0, null, 0L, TransactionEventType.TRANSACTION_STARTED, "Transaction started"
                ))
                .withMessage("occurredAt must not be null");
    }

    @Test
    void shouldRejectNullType() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TransactionExecutionEvent(0, OCCURRED_AT, 0L, null, "Transaction started"))
                .withMessage("type must not be null");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void shouldRejectMissingOrBlankDescription(String description) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TransactionExecutionEvent(
                        0, OCCURRED_AT, 0L, TransactionEventType.TRANSACTION_STARTED, description
                ))
                .withMessage("description must not be blank");
    }
}
