package com.sdlcpro.springlens.storage.jdbc.datasource;

import com.sdlcpro.springlens.model.jdbc.datasource.ConnectionPoolSnapshot;
import com.sdlcpro.springlens.model.jdbc.datasource.DataSourceInfo;
import com.sdlcpro.springlens.repository.jdbc.DataSourceInfoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class DataSourceInfoPersistenceHandlerTest {

    private static final String DATA_SOURCE_ID = "primary";

    private DataSourceInfoRepository dataSourceInfoRepository;
    private DataSourceInfoPersistenceHandler persistenceHandler;

    @BeforeEach
    void setUp() {
        dataSourceInfoRepository = mock(DataSourceInfoRepository.class);
        persistenceHandler = new DataSourceInfoPersistenceHandler(dataSourceInfoRepository);
    }

    @Test
    void shouldSaveDataSourceInfoOnceWhenCollected() {
        DataSourceInfo dataSourceInfo = mock(DataSourceInfo.class);

        persistenceHandler.onDataSourceInfoCollected(dataSourceInfo);

        verify(dataSourceInfoRepository).save(dataSourceInfo);
        verifyNoMoreInteractions(dataSourceInfoRepository);
    }

    @Test
    void shouldIgnoreWhenDataSourceInfoIsNull() {
        persistenceHandler.onDataSourceInfoCollected(null);

        verifyNoInteractions(dataSourceInfoRepository);
    }

    @Test
    void shouldSaveConnectionPoolSnapshotOnceWhenCollected() {
        ConnectionPoolSnapshot snapshot = mock(ConnectionPoolSnapshot.class);

        persistenceHandler.onConnectionPoolSnapshotCollected(DATA_SOURCE_ID, snapshot);

        verify(dataSourceInfoRepository).saveConnectionPoolSnapshot(DATA_SOURCE_ID, snapshot);
        verifyNoMoreInteractions(dataSourceInfoRepository);
    }

    @Test
    void shouldIgnoreWhenDataSourceIdIsNull() {
        ConnectionPoolSnapshot snapshot = mock(ConnectionPoolSnapshot.class);

        persistenceHandler.onConnectionPoolSnapshotCollected(null, snapshot);

        verifyNoInteractions(dataSourceInfoRepository);
    }

    @Test
    void shouldIgnoreWhenConnectionPoolSnapshotIsNull() {
        persistenceHandler.onConnectionPoolSnapshotCollected(DATA_SOURCE_ID, null);

        verifyNoInteractions(dataSourceInfoRepository);
    }

    @Test
    void shouldNotThrowWhenRepositoryIsNull() {
        DataSourceInfoPersistenceHandler handlerWithNullRepository = new DataSourceInfoPersistenceHandler(null);
        DataSourceInfo dataSourceInfo = mock(DataSourceInfo.class);
        ConnectionPoolSnapshot snapshot = mock(ConnectionPoolSnapshot.class);

        assertDoesNotThrow(() -> handlerWithNullRepository.onDataSourceInfoCollected(dataSourceInfo));
        assertDoesNotThrow(() -> handlerWithNullRepository.onConnectionPoolSnapshotCollected(DATA_SOURCE_ID, snapshot));
    }
}