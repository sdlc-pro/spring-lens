package com.sdlcpro.springlens.storage.transaction;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.listener.transaction.TransactionExecutionInfoListener;
import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionInfo;
import com.sdlcpro.springlens.model.transaction.TransactionExecutionEvent;
import com.sdlcpro.springlens.model.transaction.TransactionInfo;
import com.sdlcpro.springlens.repository.transaction.TransactionInfoRepository;
import com.sdlcpro.springlens.util.Preconditions;

import java.util.List;

/**
 * Persists collected transaction metadata, associated SQL executions, and ordered execution events
 * through a {@link TransactionInfoRepository}.
 *
 * @since 2.0.0
 */
@SpringLensInternalComponent
public class TransactionExecutionInfoPersistenceHandler implements TransactionExecutionInfoListener {

    private final TransactionInfoRepository transactionInfoRepository;

    /**
     * Creates a listener backed by the given transaction repository.
     *
     * @param transactionInfoRepository repository used to persist transaction telemetry
     * @throws IllegalArgumentException if {@code transactionInfoRepository} is {@code null}
     */
    public TransactionExecutionInfoPersistenceHandler(TransactionInfoRepository transactionInfoRepository) {
        this.transactionInfoRepository = Preconditions.requireNonNull(
                transactionInfoRepository, "TransactionInfoRepository must not be null");
    }

    /**
     * Saves the collected transaction record if present.
     *
     * @param transactionInfo the collected transaction record, or {@code null} to skip persistence
     */
    @Override
    public void onTransactionInfoCollected(TransactionInfo transactionInfo) {
        if (transactionInfo != null) {
            transactionInfoRepository.save(transactionInfo);
        }
    }

    /**
     * Saves the associated SQL executions when both the transaction ID and the list are present.
     *
     * @param transactionInfoId ID of the associated transaction
     * @param sqlExecutionInfos collected SQL executions
     * @param postTransactionExecution {@code true} for SQL executed after transaction completion,
     *        {@code false} for SQL executed within the transaction
     */
    @Override
    public void onSqlExecutionAssociated(String transactionInfoId, List<SqlExecutionInfo> sqlExecutionInfos,
                                         boolean postTransactionExecution) {
        if (transactionInfoId != null && sqlExecutionInfos != null) {
            transactionInfoRepository.saveSqlExecutionInfos(transactionInfoId, sqlExecutionInfos,
                    postTransactionExecution);
        }
    }

    /**
     * Saves the ordered execution events when both the transaction ID and the list are present.
     *
     * @param transactionInfoId ID of the associated transaction
     * @param transactionExecutionEvents collected events in execution order
     */
    @Override
    public void onTransactionEventsCollected(String transactionInfoId,
                                             List<TransactionExecutionEvent> transactionExecutionEvents) {
        if (transactionInfoId != null && transactionExecutionEvents != null) {
            transactionInfoRepository.saveTransactionExecutionEvents(transactionInfoId, transactionExecutionEvents);
        }
    }
}
