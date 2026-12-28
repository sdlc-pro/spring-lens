package com.sdlcpro.springlens.listener.jdbc;

import com.sdlcpro.springlens.model.jdbc.datasource.ConnectionPoolSnapshot;
import com.sdlcpro.springlens.model.jdbc.datasource.DataSourceInfo;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class DataSourceInfoCollectionListenerTest {

    @Test
    void shouldReceiveCollectedDataSourceInfo() {
        RecordingListener listener = new RecordingListener();
        DataSourceInfo info = mock(DataSourceInfo.class);

        listener.onDataSourceInfoCollected(info);

        assertThat(listener.dataSourceInfos).containsExactly(info);
        assertThat(listener.snapshots).isEmpty();
    }

    @Test
    void shouldReceiveConnectionPoolSnapshotForDataSourceId() {
        RecordingListener listener = new RecordingListener();
        ConnectionPoolSnapshot snapshot = mock(ConnectionPoolSnapshot.class);

        listener.onConnectionPoolSnapshotCollected("primary", snapshot);

        assertThat(listener.dataSourceIds).containsExactly("primary");
        assertThat(listener.snapshots).containsExactly(snapshot);
        assertThat(listener.dataSourceInfos).isEmpty();
    }

    private static final class RecordingListener implements DataSourceInfoCollectionListener {
        private final List<DataSourceInfo> dataSourceInfos = new ArrayList<>();
        private final List<String> dataSourceIds = new ArrayList<>();
        private final List<ConnectionPoolSnapshot> snapshots = new ArrayList<>();

        @Override
        public void onDataSourceInfoCollected(DataSourceInfo dataSourceInfo) {
            dataSourceInfos.add(dataSourceInfo);
        }

        @Override
        public void onConnectionPoolSnapshotCollected(String dataSourceId, ConnectionPoolSnapshot connectionPoolSnapshot) {
            dataSourceIds.add(dataSourceId);
            snapshots.add(connectionPoolSnapshot);
        }
    }
}
