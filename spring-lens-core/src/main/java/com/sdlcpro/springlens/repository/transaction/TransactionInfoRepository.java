package com.sdlcpro.springlens.repository.transaction;

import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionInfo;
import com.sdlcpro.springlens.model.transaction.TransactionExecutionEvent;
import com.sdlcpro.springlens.model.transaction.TransactionInfo;
import com.sdlcpro.springlens.model.transaction.TransactionSummary;
import com.sdlcpro.springlens.query.PageRequest;
import com.sdlcpro.springlens.query.PageResponse;
import com.sdlcpro.springlens.repository.PageableRepository;

import java.util.List;

/**
 * Repository interface for storing, retrieving, and querying transaction
 * telemetry records collected by Spring Lens.
 *
 * <p>This repository provides paginated access to {@link TransactionInfo}
 * records, child transactions, associated {@link SqlExecutionInfo} records,
 * and {@link TransactionExecutionEvent} records. It also supports retrieving
 * aggregated statistics through {@link TransactionSummary}.
 *
 * <p>Implementations may use in-memory storage, persistent storage, or other
 * storage mechanisms. The interface abstracts the underlying storage strategy
 * from consumers of transaction telemetry.
 *
 * @see TransactionInfo
 * @see TransactionSummary
 * @see PageableRepository
 */
public interface TransactionInfoRepository
        extends PageableRepository<TransactionInfo, String> {

    /**
     * Retrieves a page of child transactions associated with a parent transaction.
     *
     * @param parentId identifier of the parent transaction
     * @param pageRequest pagination parameters for the query
     * @return a page of child {@link TransactionInfo} records
     */
    PageResponse<TransactionInfo> findChildTransactionInfos(String parentId, PageRequest pageRequest);

    /**
     * Retrieves a page of SQL executions associated with a transaction.
     *
     * @param transactionInfoId identifier of the transaction
     * @param postTransaction {@code true} for executions after transaction completion,
     *                        {@code false} for executions within the transaction
     * @param pageRequest pagination parameters for the query
     * @return a page of matching {@link SqlExecutionInfo} records
     */
    PageResponse<SqlExecutionInfo> findSqlExecutionInfos(
            String transactionInfoId, boolean postTransaction, PageRequest pageRequest);

    /**
     * Saves SQL execution telemetry associated with a transaction.
     *
     * @param transactionInfoId identifier of the transaction
     * @param sqlExecutionInfos {@link SqlExecutionInfo} records to save
     * @param postTransactionExecution {@code true} if the SQL executions occurred after
     *                                 transaction completion, {@code false} if they occurred
     *                                 within the transaction
     */
    void saveSqlExecutionInfos(
            String transactionInfoId, List<SqlExecutionInfo> sqlExecutionInfos, boolean postTransactionExecution);

    /**
     * Retrieves a page of execution events associated with a transaction.
     *
     * @param transactionInfoId identifier of the transaction
     * @param pageRequest pagination parameters for the query
     * @return a page of {@link TransactionExecutionEvent} records
     */
    PageResponse<TransactionExecutionEvent> findTransactionExecutionEvents(
            String transactionInfoId, PageRequest pageRequest);

    /**
     * Saves the execution events that trace a transaction's lifecycle.
     *
     * @param transactionInfoId identifier of the transaction
     * @param transactionExecutionEvents {@link TransactionExecutionEvent} records to save
     */
    void saveTransactionExecutionEvents(
            String transactionInfoId, List<TransactionExecutionEvent> transactionExecutionEvents);

    /**
     * Retrieves an aggregated summary of all recorded transactions.
     *
     * <p>The summary aggregates transaction counts and distributions across all
     * available records, regardless of pagination.
     *
     * @return an aggregated {@link TransactionSummary} representing the statistics
     *         of recorded transactions
     */
    TransactionSummary getTransactionSummary();
}
