
package com.sdlcpro.springlens.model.transaction;

import com.sdlcpro.springlens.model.ErrorInfo;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class TransactionInfoTest {

    private static final Instant START_AT = Instant.parse("2026-12-09T10:00:00Z");

    @Test
    void shouldCreateTransactionInfoWithOptionalFieldsAsNull() {
        TransactionInfo info = createTransactionInfo(
                "tx-1", "sampleTransaction",
                PropagationBehavior.REQUIRED,
                IsolationLevel.READ_COMMITTED,
                "main", START_AT,
                TransactionExecutionStatus.COMMITTED
        );

        assertThat(info.id()).isEqualTo("tx-1");
        assertThat(info.parentId()).isNull();
        assertThat(info.error()).isNull();
    }

    @Test
    void shouldCreateTransactionInfoWithOptionalFields() {
        ErrorInfo error = new ErrorInfo("TestError", "Test message", "Test stack trace");

        TransactionInfo info = new TransactionInfo(
                "tx-2", "parent-1", "sampleTransaction",
                PropagationBehavior.REQUIRES_NEW,
                IsolationLevel.SERIALIZABLE,
                true, "worker-thread", START_AT, 1000L,
                TransactionExecutionStatus.ERRORED, error
        );

        assertThat(info.parentId()).isEqualTo("parent-1");
        assertThat(info.error()).isEqualTo(error);
        assertThat(info.readOnly()).isTrue();
    }

    @Test
    void shouldRejectNullId() {
        assertThatIllegalArgumentException().isThrownBy(() ->
                createTransactionInfo(null, "transaction",
                        PropagationBehavior.REQUIRED, IsolationLevel.DEFAULT,
                        "main", START_AT, TransactionExecutionStatus.COMMITTED));
    }

    @Test
    void shouldRejectNullTransactionName() {
        assertThatIllegalArgumentException().isThrownBy(() ->
                createTransactionInfo("tx-1", null,
                        PropagationBehavior.REQUIRED, IsolationLevel.DEFAULT,
                        "main", START_AT, TransactionExecutionStatus.COMMITTED));
    }

    @Test
    void shouldRejectNullPropagation() {
        assertThatIllegalArgumentException().isThrownBy(() ->
                createTransactionInfo("tx-1", "transaction",
                        null, IsolationLevel.DEFAULT,
                        "main", START_AT, TransactionExecutionStatus.COMMITTED));
    }

    @Test
    void shouldRejectNullIsolation() {
        assertThatIllegalArgumentException().isThrownBy(() ->
                createTransactionInfo("tx-1", "transaction",
                        PropagationBehavior.REQUIRED, null,
                        "main", START_AT, TransactionExecutionStatus.COMMITTED));
    }

    @Test
    void shouldRejectNullExecutedThread() {
        assertThatIllegalArgumentException().isThrownBy(() ->
                createTransactionInfo("tx-1", "transaction",
                        PropagationBehavior.REQUIRED, IsolationLevel.DEFAULT,
                        null, START_AT, TransactionExecutionStatus.COMMITTED));
    }

    @Test
    void shouldRejectNullStartAt() {
        assertThatIllegalArgumentException().isThrownBy(() ->
                createTransactionInfo("tx-1", "transaction",
                        PropagationBehavior.REQUIRED, IsolationLevel.DEFAULT,
                        "main", null, TransactionExecutionStatus.COMMITTED));
    }

    @Test
    void shouldRejectNullStatus() {
        assertThatIllegalArgumentException().isThrownBy(() ->
                createTransactionInfo("tx-1", "transaction",
                        PropagationBehavior.REQUIRED, IsolationLevel.DEFAULT,
                        "main", START_AT, null));
    }

    private TransactionInfo createTransactionInfo(
            String id,
            String transactionName,
            PropagationBehavior propagation,
            IsolationLevel isolation,
            String executedThread,
            Instant startAt,
            TransactionExecutionStatus status
    ) {
        return new TransactionInfo(
                id, null, transactionName,
                propagation, isolation, false,
                executedThread, startAt, 1000L,
                status, null
        );
    }
}
