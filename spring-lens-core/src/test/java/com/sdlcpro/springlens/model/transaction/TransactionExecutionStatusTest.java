package com.sdlcpro.springlens.model.transaction;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionExecutionStatusTest {

    @Test
    void shouldDefineStatusesInOrder() {
        assertThat(TransactionExecutionStatus.values())
                .containsExactly(TransactionExecutionStatus.COMMITTED, TransactionExecutionStatus.ROLLED_BACK, TransactionExecutionStatus.ERRORED);
    }

    @Test
    void shouldExposeDisplayLabels() {
        assertThat(TransactionExecutionStatus.COMMITTED.getLabel()).isEqualTo("Committed");
        assertThat(TransactionExecutionStatus.ROLLED_BACK.getLabel()).isEqualTo("Rolled Back");
        assertThat(TransactionExecutionStatus.ERRORED.getLabel()).isEqualTo("Errored");
    }
}
