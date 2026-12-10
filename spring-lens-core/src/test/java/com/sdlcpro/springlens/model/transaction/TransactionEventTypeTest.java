package com.sdlcpro.springlens.model.transaction;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionEventTypeTest {

    @Test
    void declaresAllTransactionConnectionAndSqlEvents() {
        assertThat(TransactionEventType.values()).containsExactly(
                TransactionEventType.TRANSACTION_STARTED,
                TransactionEventType.TRANSACTION_COMMITTED,
                TransactionEventType.TRANSACTION_ROLLED_BACK,
                TransactionEventType.TRANSACTION_ERRORED,
                TransactionEventType.CONNECTION_ACQUIRED,
                TransactionEventType.CONNECTION_RELEASED,
                TransactionEventType.EXECUTED_SQL,
                TransactionEventType.UNKNOWN
        );
    }
}
