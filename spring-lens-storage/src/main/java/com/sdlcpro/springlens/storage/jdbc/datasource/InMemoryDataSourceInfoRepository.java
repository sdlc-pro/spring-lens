package com.sdlcpro.springlens.storage.jdbc.datasource;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.model.jdbc.datasource.ConnectionPoolSnapshot;
import com.sdlcpro.springlens.model.jdbc.datasource.DataSourceInfo;
import com.sdlcpro.springlens.query.Filter;
import com.sdlcpro.springlens.query.PageRequest;
import com.sdlcpro.springlens.query.PageResponse;
import com.sdlcpro.springlens.query.QueryExecutor;
import com.sdlcpro.springlens.repository.jdbc.DataSourceInfoRepository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.CopyOnWriteArrayList;

@SpringLensInternalComponent
public class InMemoryDataSourceInfoRepository implements DataSourceInfoRepository {
    private final int connectionPoolSnapshotCapacity;
    private final List<DataSourceInfo> dataSourceInfos;
    private final Map<String, Deque<ConnectionPoolSnapshot>> connectionPoolSnapshotsMap;
    private final QueryExecutor<ConnectionPoolSnapshot> queryExecutor;

    public InMemoryDataSourceInfoRepository(int connectionPoolSnapshotCapacity) {
        if (connectionPoolSnapshotCapacity <= 0) {
            throw new IllegalArgumentException("connection pool snapshot capacity must be greater than zero");
        }

        this.connectionPoolSnapshotCapacity = connectionPoolSnapshotCapacity;
        this.dataSourceInfos = new CopyOnWriteArrayList<>();
        this.connectionPoolSnapshotsMap = new ConcurrentHashMap<>();
        this.queryExecutor = new QueryExecutor<>(ConnectionPoolSnapshot.class);
    }

    @Override
    public void save(DataSourceInfo dataSourceInfo) {
        this.dataSourceInfos.add(dataSourceInfo);
    }

    @Override
    public List<DataSourceInfo> findAll() {
        return Collections.unmodifiableList(this.dataSourceInfos);
    }

    @Override
    public Optional<DataSourceInfo> findById(String id) {
        return this.dataSourceInfos.stream()
                .filter(info -> info.id().equals(id))
                .findFirst();
    }

    @Override
    public void deleteById(String s) {
        throw new UnsupportedOperationException("Deleting datasource info by ID is not supported");
    }

    @Override
    public long count() {
        return this.dataSourceInfos.size();
    }

    @Override
    public void saveConnectionPoolSnapshot(String dataSourceId, ConnectionPoolSnapshot connectionPoolSnapshot) {
        this.connectionPoolSnapshotsMap.compute(dataSourceId, (id, currentSnapshots) -> {
            var snapshots = currentSnapshots == null
                    ? new ConcurrentLinkedDeque<ConnectionPoolSnapshot>()
                    : currentSnapshots;

            while (snapshots.size() >= this.connectionPoolSnapshotCapacity) {
                snapshots.removeLast();
            }

            snapshots.addFirst(connectionPoolSnapshot);
            return snapshots;
        });
    }

    @Override
    public PageResponse<ConnectionPoolSnapshot> findConnectionPoolSnapshot(String dataSourceId, PageRequest pageRequest) {
        if (dataSourceId == null || !this.connectionPoolSnapshotsMap.containsKey(dataSourceId)) {
            return new PageResponse<>(List.of(), pageRequest, 0L);
        }

        var snapshots = this.connectionPoolSnapshotsMap.get(dataSourceId);
        return this.queryExecutor.execute(snapshots, Filter.UNFILTERED, pageRequest);
    }
}
