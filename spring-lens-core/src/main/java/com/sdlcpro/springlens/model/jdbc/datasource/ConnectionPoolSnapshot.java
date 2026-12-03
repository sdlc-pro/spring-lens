package com.sdlcpro.springlens.model.jdbc.datasource;

import com.sdlcpro.springlens.util.Preconditions;

import java.time.Instant;

/**
 * Immutable point-in-time snapshot of a JDBC connection pool.
 *
 * <p>Captures the pool occupancy observed at one moment: how many connections
 * are in use, how many are idle, the bounds the pool was configured with and
 * the ratio of connections in use to the pool capacity.</p>
 *
 * <p>Validation rules:</p>
 * <ul>
 *     <li>timestamp must not be null.</li>
 *     <li>The counters and the usage ratio are recorded as reported by the pool
 *     implementation; a pool that does not expose one of them reports zero.</li>
 * </ul>
 *
 * @param timestamp         moment the snapshot was taken
 * @param activeConnections connections currently in use
 * @param idleConnections   connections currently idle in the pool
 * @param maximumPoolSize   maximum number of connections the pool may hold
 * @param minimumIdle       number of idle connections the pool tries to keep
 * @param demandConnections callers currently waiting for a connection
 * @param usage             ratio of active connections to the pool capacity, from 0 to 1
 */
public record ConnectionPoolSnapshot(

        Instant timestamp,

        int activeConnections,

        int idleConnections,

        int maximumPoolSize,

        int minimumIdle,

        int demandConnections,

        float usage

) {

    /**
     * Validates the snapshot timestamp.
     *
     * @throws IllegalArgumentException if timestamp is null
     */
    public ConnectionPoolSnapshot {
        Preconditions.requireNonNull(
                timestamp,
                "timestamp must not be null"
        );
    }
}
