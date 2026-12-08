package com.sdlcpro.springlens.insight.jdbc.interception;

import com.sdlcpro.springlens.insight.jdbc.delegator.AbstractDataSourceDelegator;
import com.sdlcpro.springlens.insight.jdbc.delegator.ReadOnlyConnectionDelegator;
import com.sdlcpro.springlens.insight.util.SafeListenerInvoker;
import com.sdlcpro.springlens.util.RandomIdGenerator;
import org.springframework.beans.factory.ObjectProvider;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

public final class SpringLensDataSource extends AbstractDataSourceDelegator {
    private final String id;
    private final ObjectProvider<ConnectionLifecycleListener> connectionLifecycleListenerProvider;
    private final ObjectProvider<SqlExecutionListener> queryExecutionListenerProvider;

    public SpringLensDataSource(DataSource dataSource,
                                ObjectProvider<ConnectionLifecycleListener> connectionLifecycleListenerProvider,
                                ObjectProvider<SqlExecutionListener> queryExecutionListenerProvider) {
        super(dataSource);
        this.id = generateId();
        this.connectionLifecycleListenerProvider = connectionLifecycleListenerProvider;
        this.queryExecutionListenerProvider = queryExecutionListenerProvider;
    }

    private static String generateId() {
        return RandomIdGenerator.generate(RandomIdGenerator.Length._8);
    }

    public String getId() {
        return this.id;
    }

    @Override
    public Connection getConnection() throws SQLException {
        this.awareBeforeAcquireConnection();
        Connection connection;
        try {
            connection = super.getConnection();
        } catch (SQLException ex) {
            this.awareConnectionAcquisitionFailed(ex);
            throw ex;
        }

        var connectionLifecycleContext = createConnectionContext(connection);
        var connectionInterceptor = new ConnectionInterceptor(
                this,
                connection,
                connectionLifecycleContext,
                this.connectionLifecycleListenerProvider,
                this.queryExecutionListenerProvider
        );
        this.awareConnectionAcquired(connectionLifecycleContext);
        return connectionInterceptor;
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        this.awareBeforeAcquireConnection();
        Connection connection;
        try {
            connection = super.getConnection(username, password);
        } catch (SQLException ex) {
            this.awareConnectionAcquisitionFailed(ex);
            throw ex;
        }

        var connectionLifecycleContext = createConnectionContext(connection);
        var connectionInterceptor = new ConnectionInterceptor(
                this,
                connection,
                connectionLifecycleContext,
                this.connectionLifecycleListenerProvider,
                this.queryExecutionListenerProvider
        );
        this.awareConnectionAcquired(connectionLifecycleContext);
        return connectionInterceptor;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T unwrap(Class<T> iface) throws SQLException {
        if (iface.isInstance(this)) {
            return (T) this;
        }
        return super.dataSource.unwrap(iface);
    }

    @Override
    public boolean isWrapperFor(Class<?> iface) throws SQLException {
        return (iface.isInstance(this) || super.dataSource.isWrapperFor(iface));
    }

    private void awareBeforeAcquireConnection() {
        SafeListenerInvoker.orderedInvoke(
                this.connectionLifecycleListenerProvider,
                this,
                ConnectionLifecycleListener::beforeConnectionAcquire
        );
    }

    private void awareConnectionAcquisitionFailed(SQLException sqlException) {
        SafeListenerInvoker.orderedInvoke(
                this.connectionLifecycleListenerProvider,
                this,
                sqlException,
                ConnectionLifecycleListener::onConnectionAcquireFailed
        );
    }

    private void awareConnectionAcquired(ConnectionLifecycleContext connectionLifecycleContext) {
        SafeListenerInvoker.orderedInvoke(
                this.connectionLifecycleListenerProvider,
                connectionLifecycleContext,
                ConnectionLifecycleListener::onConnectionAcquired
        );
    }

    private ConnectionLifecycleContext createConnectionContext(Connection connection) {
        var readOnlyConnection = connection instanceof ReadOnlyConnectionDelegator
                ? connection
                : new ReadOnlyConnectionDelegator(connection);

        return new ConnectionLifecycleContext(this, readOnlyConnection);
    }
}
