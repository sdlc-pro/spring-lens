package com.sdlcpro.springlens.listener.jdbc;

import com.sdlcpro.springlens.model.jdbc.datasource.ConnectionPoolSnapshot;
import com.sdlcpro.springlens.model.jdbc.datasource.DataSourceInfo;

/**
 * Callback interface for receiving datasource telemetry collected by Spring Lens.
 *
 * <p>This listener decouples datasource metadata discovery and connection pool
 * snapshot collection from downstream consumers such as in-memory repositories,
 * persistence handlers, metrics exporters, or diagnostic monitors.</p>
 *
 * <p>Two distinct telemetry events are published:</p>
 * <ul>
 *     <li>{@link #onDataSourceInfoCollected(DataSourceInfo)} &mdash; when the
 *     metadata of a datasource has been inspected and collected.</li>
 *     <li>{@link #onConnectionPoolSnapshotCollected(String, ConnectionPoolSnapshot)}
 *     &mdash; when a point-in-time connection pool snapshot has been captured for
 *     a specific datasource.</li>
 * </ul>
 *
 * @see DataSourceInfo
 * @see ConnectionPoolSnapshot
 */
public interface DataSourceInfoCollectionListener {

    /**
     * Invoked when metadata for a datasource has been collected.
     *
     * @param dataSourceInfo the collected datasource metadata
     */
    void onDataSourceInfoCollected(DataSourceInfo dataSourceInfo);

    /**
     * Invoked when a connection pool telemetry snapshot has been captured
     * for the datasource identified by {@code dataSourceId}.
     *
     * @param dataSourceId           identifier of the datasource the snapshot belongs to
     * @param connectionPoolSnapshot the captured connection pool snapshot
     */
    void onConnectionPoolSnapshotCollected(String dataSourceId, ConnectionPoolSnapshot connectionPoolSnapshot);
}