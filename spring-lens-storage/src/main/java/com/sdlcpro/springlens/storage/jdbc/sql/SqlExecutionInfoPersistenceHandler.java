package com.sdlcpro.springlens.storage.jdbc.sql;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.listener.jdbc.SqlExecutionInfoCollectionListener;
import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionInfo;
import com.sdlcpro.springlens.repository.jdbc.SqlExecutionInfoRepository;

/**
 * Persistence handler that bridges SQL execution telemetry collection and storage
 * for {@link SqlExecutionInfo} instances.
 *
 * <p>This component listens for collected {@link SqlExecutionInfo} events
 * via the {@link SqlExecutionInfoCollectionListener} callback and delegates
 * persistence to {@link SqlExecutionInfoRepository}.</p>
 *
 * @since 1.0.0
 */
@SpringLensInternalComponent
public class SqlExecutionInfoPersistenceHandler implements SqlExecutionInfoCollectionListener {

    private final SqlExecutionInfoRepository sqlExecutionInfoRepository;

    /**
     * Creates a new persistence handler backed by the given repository.
     *
     * @param sqlExecutionInfoRepository repository used to persist collected SQL execution info
     */
    public SqlExecutionInfoPersistenceHandler(SqlExecutionInfoRepository sqlExecutionInfoRepository) {
        this.sqlExecutionInfoRepository = sqlExecutionInfoRepository;
    }

    /**
     * Persists the collected {@link SqlExecutionInfo} event when both the event
     * and underlying repository are non-null.
     *
     * @param sqlExecutionInfo collected SQL execution telemetry record
     */
    @Override
    public void onSqlExecutionInfoCollected(SqlExecutionInfo sqlExecutionInfo) {
        if (sqlExecutionInfo != null && this.sqlExecutionInfoRepository != null) {
            this.sqlExecutionInfoRepository.save(sqlExecutionInfo);
        }
    }
}