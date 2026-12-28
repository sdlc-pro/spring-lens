package com.sdlcpro.springlens.storage.jdbc.datasource;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.listener.jdbc.DataSourceInfoCollectionListener;
import com.sdlcpro.springlens.model.jdbc.datasource.ConnectionPoolSnapshot;
import com.sdlcpro.springlens.model.jdbc.datasource.DataSourceInfo;
import com.sdlcpro.springlens.repository.jdbc.DataSourceInfoRepository;

/**
 * Persistence handler that bridges datasource telemetry collection and storage
 * for {@link DataSourceInfo} metadata and {@link ConnectionPoolSnapshot} records.
 *
 * <p>This component listens for collected datasource events via the
 * {@link DataSourceInfoCollectionListener} callbacks and delegates persistence to
 * {@link DataSourceInfoRepository}. Null inputs are ignored, so a missing
 * payload never reaches the repository.</p>
 *
 * @since 2.0.0
 */
@SpringLensInternalComponent
public class DataSourceInfoPersistenceHandler implements DataSourceInfoCollectionListener {

    private final DataSourceInfoRepository dataSourceInfoRepository;

    /**
     * Creates a new persistence handler backed by the given repository.
     *
     * @param dataSourceInfoRepository repository used to persist collected datasource
     *                                 metadata and connection pool snapshots
     */
    public DataSourceInfoPersistenceHandler(DataSourceInfoRepository dataSourceInfoRepository) {
        this.dataSourceInfoRepository = dataSourceInfoRepository;
    }

    /**
     * Persists the collected {@link DataSourceInfo} when both the metadata
     * and the underlying repository are non-null.
     *
     * @param dataSourceInfo the collected datasource metadata
     */
    @Override
    public void onDataSourceInfoCollected(DataSourceInfo dataSourceInfo) {
        if (dataSourceInfo != null && this.dataSourceInfoRepository != null) {
            this.dataSourceInfoRepository.save(dataSourceInfo);
        }
    }

    /**
     * Persists the collected {@link ConnectionPoolSnapshot} for the given datasource
     * when the datasource identifier, the snapshot and the underlying repository
     * are all non-null.
     *
     * @param dataSourceId           identifier of the datasource the snapshot belongs to
     * @param connectionPoolSnapshot the captured connection pool snapshot
     */
    @Override
    public void onConnectionPoolSnapshotCollected(String dataSourceId, ConnectionPoolSnapshot connectionPoolSnapshot) {
        if (dataSourceId != null && connectionPoolSnapshot != null && this.dataSourceInfoRepository != null) {
            this.dataSourceInfoRepository.saveConnectionPoolSnapshot(dataSourceId, connectionPoolSnapshot);
        }
    }
}