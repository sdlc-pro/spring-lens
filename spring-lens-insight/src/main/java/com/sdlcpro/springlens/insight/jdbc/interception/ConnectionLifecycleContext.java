package com.sdlcpro.springlens.insight.jdbc.interception;

import com.sdlcpro.springlens.util.Preconditions;

import java.sql.Connection;
import java.time.Instant;

public final class ConnectionLifecycleContext {
    private final SpringLensDataSource dataSource;
    private final Connection connection;
    private Instant acquiredAt;
    private long durationNanos;

    public ConnectionLifecycleContext(SpringLensDataSource dataSource, Connection connection) {
        Preconditions.requireNonNull(dataSource, "The instance of SpringLensDataSource must not be null");
        Preconditions.requireNonNull(connection, "The instance of connection must not be null");
        this.dataSource = dataSource;
        this.connection = connection;
    }

    public SpringLensDataSource getDataSource() {
        return this.dataSource;
    }

    public Connection getConnection() {
        return this.connection;
    }

    public Instant getAcquiredAt() {
        return this.acquiredAt;
    }

    void setAcquiredAt(Instant acquiredAt) {
        this.acquiredAt = acquiredAt;
    }

    public long getDurationNanos() {
        return this.durationNanos;
    }

    void setDurationNanos(long durationNanos) {
        this.durationNanos = durationNanos;
    }
}
