package com.sdlcpro.springlens.listener.transaction;

import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionInfo;
import com.sdlcpro.springlens.model.transaction.TransactionExecutionEvent;
import com.sdlcpro.springlens.model.transaction.TransactionInfo;

import java.util.List;

/**
 * Callback interface for receiving transaction execution telemetry collected by Spring Lens.
 *
 * <p>Implementations receive {@link TransactionInfo} records, associated
 * {@link SqlExecutionInfo} records, and collected {@link TransactionExecutionEvent} records.
 *
 * @see TransactionInfo
 * @see SqlExecutionInfo
 * @see TransactionExecutionEvent
 */
public interface TransactionInfoCollectionListener {

    /**
     * Invoked when a {@link TransactionInfo} record is collected.
     *
     * @param transactionInfo the collected transaction telemetry record
     */
    void onTransactionInfoCollected(TransactionInfo transactionInfo);

    /**
     * Invoked when {@link SqlExecutionInfo} records are associated with a transaction.
     *
     * @param transactionInfoId the identifier of the associated {@link TransactionInfo} record
     * @param sqlExecutionInfos the SQL execution telemetry records associated with the transaction
     * @param postTransactionExecution whether the SQL executions occurred after transaction completion
     */
    void onSqlExecutionAssociated(String transactionInfoId, List<SqlExecutionInfo> sqlExecutionInfos,
                                  boolean postTransactionExecution);

    /**
     * Invoked when {@link TransactionExecutionEvent} records are collected for a transaction.
     *
     * @param transactionInfoId the identifier of the associated {@link TransactionInfo} record
     * @param transactionExecutionEvents the collected transaction execution events
     */
    void onTransactionEventsCollected(String transactionInfoId,
                                      List<TransactionExecutionEvent> transactionExecutionEvents);
}
