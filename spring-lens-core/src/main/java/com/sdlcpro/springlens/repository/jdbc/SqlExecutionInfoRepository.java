package com.sdlcpro.springlens.repository.jdbc;

import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionInfo;
import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionSummary;
import com.sdlcpro.springlens.repository.PageableRepository;

/**
 * Repository interface for storing, retrieving, and querying SQL execution
 * telemetry records collected by Spring Lens.
 *
 * <p>This repository provides paginated access to {@link SqlExecutionInfo}
 * records and supports retrieving aggregated statistics across all recorded
 * SQL executions through {@link SqlExecutionSummary}.
 *
 * <p>Implementations may use in-memory storage, persistent storage, or other
 * storage mechanisms. The interface abstracts the underlying storage strategy
 * from consumers of SQL execution telemetry.
 *
 * @see SqlExecutionInfo
 * @see SqlExecutionSummary
 * @see PageableRepository
 */
public interface SqlExecutionInfoRepository
        extends PageableRepository<SqlExecutionInfo, String> {

    /**
     * Retrieves an aggregated summary of all recorded SQL execution telemetry.
     *
     * <p>The summary aggregates execution counts, SQL statement categories,
     * execution type and status distributions, and execution duration metrics
     * across all available records, regardless of pagination, without modifying
     * repository contents.
     *
     * @return an aggregated {@link SqlExecutionSummary} representing the
     *         statistics of recorded SQL executions; never {@code null}
     */
    SqlExecutionSummary getSqlExecutionSummary();
}