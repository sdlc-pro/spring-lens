package com.sdlcpro.springlens.insight.jdbc.sql;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.insight.jdbc.interception.SqlExecutionContext;
import com.sdlcpro.springlens.insight.jdbc.interception.SqlExecutionListener;
import com.sdlcpro.springlens.insight.util.SafeListenerInvoker;
import com.sdlcpro.springlens.listener.jdbc.SqlExecutionInfoCollectionListener;
import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionInfo;
import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionStatus;
import com.sdlcpro.springlens.util.ExceptionUtils;
import org.springframework.beans.factory.ObjectProvider;

@SpringLensInternalComponent
public final class SqlExecutionInfoCollector implements SqlExecutionListener {
    private final ObjectProvider<SqlExecutionInfoCollectionListener> sqlQueryExecutionInfoCollectionListenerProvider;

    public SqlExecutionInfoCollector(ObjectProvider<SqlExecutionInfoCollectionListener> sqlQueryExecutionInfoCollectionListenerProvider) {
        this.sqlQueryExecutionInfoCollectionListenerProvider = sqlQueryExecutionInfoCollectionListenerProvider;
    }

    @Override
    public void afterExecute(SqlExecutionContext context) {
        if (context == null) {
            return;
        }

        Throwable error = context.getError();
        SqlExecutionStatus status = error == null ? SqlExecutionStatus.SUCCESS : SqlExecutionStatus.FAILED;
        var sqlQueryExecutionInfo = new SqlExecutionInfo(
                SqlExecutionInfoIdGenerator.getDefaultInstance().generate(),
                context.getDataSourceId(),
                context.getStatements(),
                context.getExecutionType(),
                context.getExecutedThread(),
                context.getExecutedAt(),
                context.getDurationNanos(),
                status,
                ExceptionUtils.resolveErrorInfo(error)
        );

        this.awareListeners(sqlQueryExecutionInfo);
    }

    private void awareListeners(SqlExecutionInfo sqlExecutionInfo) {
        SafeListenerInvoker.orderedInvoke(
                sqlQueryExecutionInfoCollectionListenerProvider,
                sqlExecutionInfo,
                SqlExecutionInfoCollectionListener::onSqlExecutionInfoCollected
        );
    }
}
