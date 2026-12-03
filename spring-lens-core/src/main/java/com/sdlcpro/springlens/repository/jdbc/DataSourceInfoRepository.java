package com.sdlcpro.springlens.repository.jdbc;

import com.sdlcpro.springlens.model.jdbc.datasource.ConnectionPoolSnapshot;
import com.sdlcpro.springlens.model.jdbc.datasource.DataSourceInfo;
import com.sdlcpro.springlens.query.PageRequest;
import com.sdlcpro.springlens.query.PageResponse;
import com.sdlcpro.springlens.repository.Repository;

/**
 * Repository interface for datasource metadata and connection pool telemetry
 * collected by Spring Lens.
 *
 * <p>Datasource metadata is stored and looked up through the generic
 * {@link Repository} contract, keyed by the datasource identifier. Connection
 * pool snapshots are recorded per datasource and read back page by page, so a
 * caller can follow how a pool filled up over time without loading every
 * snapshot into memory.</p>
 *
 * <p>Implementations may use in-memory storage, persistent storage, or other
 * storage mechanisms. The interface abstracts the underlying storage strategy
 * from consumers of datasource telemetry.</p>
 *
 * @see DataSourceInfo
 * @see ConnectionPoolSnapshot
 * @see Repository
 */
public interface DataSourceInfoRepository
        extends Repository<DataSourceInfo, String> {

    /**
     * Records one connection pool snapshot under the given datasource.
     *
     * <p>Snapshots are kept in the order they are recorded; recording the same
     * snapshot twice stores it twice, because each one is a measurement at a
     * different moment.</p>
     *
     * @param dataSourceId           identifier of the datasource the snapshot belongs to;
     *                               must not be null or blank
     * @param connectionPoolSnapshot snapshot to record; must not be null
     * @throws IllegalArgumentException if dataSourceId is null or blank, or if
     *                                  connectionPoolSnapshot is null
     */
    void saveConnectionPoolSnapshot(String dataSourceId, ConnectionPoolSnapshot connectionPoolSnapshot);

    /**
     * Reads one page of connection pool snapshots recorded for a datasource.
     *
     * <p>Only snapshots recorded under {@code dataSourceId} are returned. A
     * datasource with no recorded snapshots yields an empty page rather than
     * {@code null}.</p>
     *
     * @param dataSourceId identifier of the datasource to read; must not be null or blank
     * @param pageRequest  page number, page size and sort order to apply; must not be null
     * @return the requested page of {@link ConnectionPoolSnapshot} records; never {@code null}
     * @throws IllegalArgumentException if dataSourceId is null or blank, or if pageRequest is null
     */
    PageResponse<ConnectionPoolSnapshot> findConnectionPoolSnapshot(String dataSourceId, PageRequest pageRequest);
}
