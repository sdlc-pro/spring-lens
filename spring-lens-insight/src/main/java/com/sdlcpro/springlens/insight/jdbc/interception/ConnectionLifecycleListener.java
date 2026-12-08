package com.sdlcpro.springlens.insight.jdbc.interception;

import java.sql.SQLException;

public interface ConnectionLifecycleListener {
    default void beforeConnectionAcquire(SpringLensDataSource dataSource) {}

    default void onConnectionAcquireFailed(SpringLensDataSource dataSource, SQLException sqlException) {}

    default void onConnectionAcquired(ConnectionLifecycleContext context) {}

    default void onConnectionReleased(ConnectionLifecycleContext context) {}
}
