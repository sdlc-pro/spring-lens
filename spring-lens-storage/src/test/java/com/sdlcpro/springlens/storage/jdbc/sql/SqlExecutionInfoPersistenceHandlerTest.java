package com.sdlcpro.springlens.storage.jdbc.sql;

import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionInfo;
import com.sdlcpro.springlens.repository.jdbc.SqlExecutionInfoRepository;
import com.sdlcpro.springlens.storage.jdbc.sql.SqlExecutionInfoPersistenceHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class SqlExecutionInfoPersistenceHandlerTest {

    private SqlExecutionInfoRepository sqlExecutionInfoRepository;
    private SqlExecutionInfoPersistenceHandler persistenceHandler;

    @BeforeEach
    void setUp() {
        sqlExecutionInfoRepository = mock(SqlExecutionInfoRepository.class);
        persistenceHandler = new SqlExecutionInfoPersistenceHandler(sqlExecutionInfoRepository);
    }

    @Test
    void shouldSaveSqlExecutionInfoOnceWhenCollected() {
        SqlExecutionInfo sqlExecutionInfo = mock(SqlExecutionInfo.class);

        persistenceHandler.onSqlExecutionInfoCollected(sqlExecutionInfo);

        verify(sqlExecutionInfoRepository).save(sqlExecutionInfo);
        verifyNoMoreInteractions(sqlExecutionInfoRepository);
    }

    @Test
    void shouldIgnoreWhenSqlExecutionInfoIsNull() {
        persistenceHandler.onSqlExecutionInfoCollected(null);

        verifyNoInteractions(sqlExecutionInfoRepository);
    }

    @Test
    void shouldNotThrowWhenRepositoryIsNull() {
        SqlExecutionInfoPersistenceHandler handlerWithNullRepository = new SqlExecutionInfoPersistenceHandler(null);
        SqlExecutionInfo sqlExecutionInfo = mock(SqlExecutionInfo.class);

        assertDoesNotThrow(() -> handlerWithNullRepository.onSqlExecutionInfoCollected(sqlExecutionInfo));
    }
}