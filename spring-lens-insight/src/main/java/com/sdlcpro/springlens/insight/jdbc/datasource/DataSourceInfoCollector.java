package com.sdlcpro.springlens.insight.jdbc.datasource;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.insight.jdbc.interception.ConnectionLifecycleContext;
import com.sdlcpro.springlens.insight.jdbc.interception.ConnectionLifecycleListener;
import com.sdlcpro.springlens.insight.jdbc.interception.SpringLensDataSource;
import com.sdlcpro.springlens.insight.util.SafeListenerInvoker;
import com.sdlcpro.springlens.listener.jdbc.DataSourceInfoCollectionListener;
import com.sdlcpro.springlens.model.jdbc.datasource.ConnectionPoolSnapshot;
import com.sdlcpro.springlens.model.jdbc.datasource.DataSourceInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.jdbc.metadata.DataSourcePoolMetadata;
import org.springframework.boot.jdbc.metadata.DataSourcePoolMetadataProvider;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@SpringLensInternalComponent
public class DataSourceInfoCollector implements SmartInitializingSingleton, ConnectionLifecycleListener {
    private static final Logger logger = LoggerFactory.getLogger(DataSourceInfoCollector.class);
    private static final AtomicBoolean INITIALIZED = new AtomicBoolean(false);

    private final ObjectProvider<DataSource> dataSourceProvider;
    private final ObjectProvider<DataSourceInfoCollectionListener> dataSourceInfoCollectionListenerProvider;
    private final ObjectProvider<DataSourcePoolMetadataProvider> poolMetadataObjectProvider;

    private final Map<String, Integer> demandConnectionsMap;
    private List<DataSourcePoolMetadataProvider> poolMetadataProviders;

    public DataSourceInfoCollector(ObjectProvider<DataSource> dataSourceProvider,
                                   ObjectProvider<DataSourceInfoCollectionListener> dataSourceInfoCollectionListenerProvider,
                                   ObjectProvider<DataSourcePoolMetadataProvider> poolMetadataObjectProvider) {
        this.dataSourceProvider = dataSourceProvider;
        this.dataSourceInfoCollectionListenerProvider = dataSourceInfoCollectionListenerProvider;
        this.poolMetadataObjectProvider = poolMetadataObjectProvider;
        this.demandConnectionsMap = new ConcurrentHashMap<>();
    }

    @Override
    public void afterSingletonsInstantiated() {
        if (INITIALIZED.compareAndSet(false, true)) {
            this.resolveDataSourceInfo();
            this.resolvePoolMetadataProvider();
        }
    }

    private void resolveDataSourceInfo() {
        var dataSourceInfos = new ArrayList<DataSourceInfo>();
        for (DataSource dataSource : this.dataSourceProvider) {
            try {
                if (dataSource.isWrapperFor(SpringLensDataSource.class)) {
                    var springLensDataSource = dataSource.unwrap(SpringLensDataSource.class);
                    var dataSourceId = springLensDataSource.getId();
                    var dataSourceInfo = createDataSourceInfo(dataSourceId, dataSource);
                    dataSourceInfos.add(dataSourceInfo);
                }
            } catch (SQLException e) {
                logger.debug("Failed to resolve and prepare the DataSourceInfo");
            }
        }

        this.awareDataSourceInfo(dataSourceInfos);
    }

    private static DataSourceInfo createDataSourceInfo(String dataSourceId, DataSource dataSource) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            return new DataSourceInfo(
                    dataSourceId,
                    resolveActualImplementedClass(dataSource),
                    JdbcUrlSanitizer.sanitize(metaData.getURL()),
                    metaData.getUserName(),
                    metaData.getDriverName(),
                    metaData.getDriverVersion(),
                    metaData.getDatabaseProductName()
            );
        }
    }

    private static String resolveActualImplementedClass(DataSource dataSource) {
        if (dataSource == null) {
            return null;
        }

        try {
            return dataSource.unwrap(DataSource.class).getClass().getName();
        } catch (Exception e) {
            return dataSource.getClass().getName();
        }
    }

    private void resolvePoolMetadataProvider() {
        this.poolMetadataProviders = this.poolMetadataObjectProvider.stream()
                .toList();
    }

    @Override
    public void beforeConnectionAcquire(SpringLensDataSource dataSource) {
        if (dataSource != null) {
            this.demandConnectionsMap.compute(dataSource.getId(), (ds, count) -> count == null ? 1 : count + 1);
            this.extractAndPublishConnectionPoolSnapshot(dataSource);
        }
    }

    @Override
    public void onConnectionAcquireFailed(SpringLensDataSource dataSource, SQLException sqlException) {
        this.decrementConnectionDemandAndPublish(dataSource);
    }

    @Override
    public void onConnectionReleased(ConnectionLifecycleContext context) {
        if (context != null) {
            this.decrementConnectionDemandAndPublish(context.getDataSource());
        }
    }

    private void decrementConnectionDemandAndPublish(SpringLensDataSource dataSource) {
        if (dataSource != null) {
            this.demandConnectionsMap.computeIfPresent(dataSource.getId(), (ds, count) -> Math.max(0, count - 1));
            this.extractAndPublishConnectionPoolSnapshot(dataSource);
        }
    }

    public void extractAndPublishConnectionPoolSnapshot(DataSource dataSource) {
        if (this.poolMetadataProviders == null || this.poolMetadataProviders.isEmpty()) {
            return;
        }

        String dataSourceId;
        try {
            dataSourceId = dataSource.unwrap(SpringLensDataSource.class).getId();
            if (dataSourceId == null) {
                return;
            }
        } catch (SQLException ex) {
            logger.debug("Failed to unwrap DataSource for SpringLensDataSource implementation, Ex: {}", ex.getMessage());
            return;
        }

        for (DataSourcePoolMetadataProvider provider : poolMetadataProviders) {
            DataSourcePoolMetadata metadata = provider.getDataSourcePoolMetadata(dataSource);
            if (metadata != null) {
                var active = metadata.getActive();
                var idle = metadata.getIdle();
                var max = metadata.getMax();
                var min = metadata.getMin();
                var demand = this.demandConnectionsMap.getOrDefault(dataSourceId, 0);
                var usage = metadata.getUsage();
                var snapshot = new ConnectionPoolSnapshot(
                        Instant.now(),
                        active == null ? 0 : active,
                        idle == null ? 0 : idle,
                        max == null ? 0 : max,
                        min == null ? 0 : min,
                        demand == null ? 0 : demand,
                        usage == null ? 0.0f : usage
                );
                this.awareConnectionPoolSnapshot(dataSourceId, snapshot);
                break;
            }
        }
    }

    private void awareDataSourceInfo(List<DataSourceInfo> dataSourceInfos) {
        dataSourceInfos.forEach(dataSourceInfo -> SafeListenerInvoker.orderedInvoke(
                this.dataSourceInfoCollectionListenerProvider,
                dataSourceInfo,
                DataSourceInfoCollectionListener::onDataSourceInfoCollected
        ));
    }

    private void awareConnectionPoolSnapshot(String dataSourceId, ConnectionPoolSnapshot connectionPoolSnapshot) {
        SafeListenerInvoker.invoke(
                this.dataSourceInfoCollectionListenerProvider,
                dataSourceId,
                connectionPoolSnapshot,
                DataSourceInfoCollectionListener::onConnectionPoolSnapshotCollected
        );
    }
}
