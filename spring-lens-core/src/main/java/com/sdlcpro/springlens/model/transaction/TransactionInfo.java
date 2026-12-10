
package com.sdlcpro.springlens.model.transaction;

import com.sdlcpro.springlens.model.ErrorInfo;
import com.sdlcpro.springlens.util.Preconditions;

import java.time.Instant;

/**
 * Represents information about an executed transaction.
 *
 * @param id unique identifier of the transaction
 * @param parentId identifier of the parent transaction, or null for top-level transactions
 * @param transactionName name of the transaction
 * @param propagation propagation behavior of the transaction
 * @param isolation isolation level of the transaction
 * @param readOnly whether the transaction is read-only
 * @param executedThread name of the thread that executed the transaction
 * @param startAt time when the transaction started
 * @param durationNanos transaction execution duration in nanoseconds
 * @param status execution status of the transaction
 * @param error error information, or null if no error occurred
 */
public record TransactionInfo(
        String id,
        String parentId,
        String transactionName,
        PropagationBehavior propagation,
        IsolationLevel isolation,
        boolean readOnly,
        String executedThread,
        Instant startAt,
        long durationNanos,
        TransactionExecutionStatus status,
        ErrorInfo error
) {

    /**
     * Validates the required transaction information.
     */
    public TransactionInfo {
        Preconditions.hasText(id, "Transaction ID must not be blank");
        Preconditions.hasText(transactionName, "Transaction name must not be blank");
        Preconditions.requireNonNull(propagation, "Propagation must not be null");
        Preconditions.requireNonNull(isolation, "Isolation must not be null");
        Preconditions.hasText(executedThread, "Executed thread must not be blank");
        Preconditions.requireNonNull(startAt, "Start time must not be null");
        Preconditions.requireNonNull(status, "Status must not be null");
    }
}
