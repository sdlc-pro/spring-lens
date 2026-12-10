package com.sdlcpro.springlens.model.transaction;

/**
 * Identifies an event recorded during a database transaction's execution.
 *
 * <p>The event types cover transaction boundary transitions, connection lifecycle
 * changes, SQL statement execution, and unrecognized events.</p>
 */
public enum TransactionEventType {

    /** A transaction has started. */
    TRANSACTION_STARTED,

    /** A transaction has committed successfully. */
    TRANSACTION_COMMITTED,

    /** A transaction has been rolled back. */
    TRANSACTION_ROLLED_BACK,

    /** A transaction has failed with an error. */
    TRANSACTION_ERRORED,

    /** A database connection has been acquired for transaction work. */
    CONNECTION_ACQUIRED,

    /** A database connection has been released after transaction work. */
    CONNECTION_RELEASED,

    /** A SQL statement has been executed within the transaction. */
    EXECUTED_SQL,

    /** The event could not be classified as a known transaction event. */
    UNKNOWN
}
