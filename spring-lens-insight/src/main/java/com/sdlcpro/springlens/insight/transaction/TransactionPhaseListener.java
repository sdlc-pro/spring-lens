package com.sdlcpro.springlens.insight.transaction;

import com.sdlcpro.springlens.model.transaction.TransactionExecutionStatus;
import org.springframework.transaction.TransactionDefinition;

/**
 * Listener interface for observing transaction boundary transitions during Spring transaction execution.
 * <p>
 * Implementations can hook into the lifecycle of a transaction to inspect its definition before it starts,
 * check the outcome or any exception after starting, and handle completion events.
 */
public interface TransactionPhaseListener {

    /**
     * Invoked immediately before a transaction begins.
     *
     * @param definition the {@link TransactionDefinition} describing the transaction attributes
     */
    void beforeBegin(TransactionDefinition definition);

    /**
     * Invoked after an attempt to start a transaction has completed.
     *
     * @param throwable any {@link Throwable} thrown while attempting to begin the transaction,
     *                  or {@code null} if the transaction started cleanly
     */
    void afterBegin(Throwable throwable);

    /**
     * Invoked when the transaction finishes or aborts.
     *
     * @param status    the resolved {@link TransactionExecutionStatus} of the completed transaction
     * @param throwable any {@link Throwable} thrown during transaction completion,
     *                  or {@code null} if completion succeeded without error
     */
    void afterComplete(TransactionExecutionStatus status, Throwable throwable);
}