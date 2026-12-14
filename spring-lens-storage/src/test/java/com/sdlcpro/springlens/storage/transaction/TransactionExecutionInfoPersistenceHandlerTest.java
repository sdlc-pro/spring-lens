package com.sdlcpro.springlens.storage.transaction;

import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionInfo;
import com.sdlcpro.springlens.model.transaction.TransactionExecutionEvent;
import com.sdlcpro.springlens.model.transaction.TransactionInfo;
import com.sdlcpro.springlens.repository.transaction.TransactionInfoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class TransactionExecutionInfoPersistenceHandlerTest {

    private static final String TRANSACTION_INFO_ID = "transaction-1";

    private TransactionInfoRepository transactionInfoRepository;
    private TransactionExecutionInfoPersistenceHandler persistenceHandler;

    @BeforeEach
    void setUp() {
        transactionInfoRepository = mock(TransactionInfoRepository.class);
        persistenceHandler = new TransactionExecutionInfoPersistenceHandler(transactionInfoRepository);
    }

    @Test
    void shouldRejectNullRepository() {
        assertThrows(IllegalArgumentException.class, () -> new TransactionExecutionInfoPersistenceHandler(null));
    }

    @Test
    void shouldSaveCollectedTransactionInfo() {
        TransactionInfo transactionInfo = mock(TransactionInfo.class);

        persistenceHandler.onTransactionInfoCollected(transactionInfo);

        verify(transactionInfoRepository).save(transactionInfo);
        verifyNoMoreInteractions(transactionInfoRepository);
    }

    @Test
    void shouldIgnoreNullTransactionInfo() {
        persistenceHandler.onTransactionInfoCollected(null);

        verifyNoInteractions(transactionInfoRepository);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void shouldSaveAssociatedSqlExecutionsWithTimingFlag(boolean postTransactionExecution) {
        List<SqlExecutionInfo> sqlExecutionInfos = List.of(mock(SqlExecutionInfo.class));

        persistenceHandler.onSqlExecutionAssociated(TRANSACTION_INFO_ID, sqlExecutionInfos, postTransactionExecution);

        verify(transactionInfoRepository).saveSqlExecutionInfos(TRANSACTION_INFO_ID, sqlExecutionInfos,
                postTransactionExecution);
        verifyNoMoreInteractions(transactionInfoRepository);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void shouldIgnoreSqlExecutionsWhenTransactionIdOrListIsNull(boolean postTransactionExecution) {
        List<SqlExecutionInfo> sqlExecutionInfos = List.of(mock(SqlExecutionInfo.class));

        persistenceHandler.onSqlExecutionAssociated(null, sqlExecutionInfos, postTransactionExecution);
        persistenceHandler.onSqlExecutionAssociated(TRANSACTION_INFO_ID, null, postTransactionExecution);

        verifyNoInteractions(transactionInfoRepository);
    }

    @Test
    void shouldSaveCollectedTransactionEventsInOrder() {
        List<TransactionExecutionEvent> transactionExecutionEvents = List.of(
                mock(TransactionExecutionEvent.class), mock(TransactionExecutionEvent.class));

        persistenceHandler.onTransactionEventsCollected(TRANSACTION_INFO_ID, transactionExecutionEvents);

        verify(transactionInfoRepository).saveTransactionExecutionEvents(TRANSACTION_INFO_ID, transactionExecutionEvents);
        verifyNoMoreInteractions(transactionInfoRepository);
    }

    @Test
    void shouldIgnoreTransactionEventsWhenTransactionIdOrListIsNull() {
        List<TransactionExecutionEvent> transactionExecutionEvents = List.of(mock(TransactionExecutionEvent.class));

        persistenceHandler.onTransactionEventsCollected(null, transactionExecutionEvents);
        persistenceHandler.onTransactionEventsCollected(TRANSACTION_INFO_ID, null);

        verifyNoInteractions(transactionInfoRepository);
    }
}
