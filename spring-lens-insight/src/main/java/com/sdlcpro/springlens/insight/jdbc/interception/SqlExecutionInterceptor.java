package com.sdlcpro.springlens.insight.jdbc.interception;

import com.sdlcpro.springlens.insight.jdbc.delegator.ReadOnlyConnectionDelegator;
import com.sdlcpro.springlens.insight.util.SafeListenerInvoker;
import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionType;
import com.sdlcpro.springlens.model.jdbc.sql.SqlStatementEntry;
import com.sdlcpro.springlens.time.AnchoredClock;
import org.springframework.beans.factory.ObjectProvider;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

final class SqlExecutionInterceptor implements InvocationHandler {
    private static final Map<String, SqlOperation> INTERCEPTOR_METHOD_OPERATIONS;

    private final ReentrantLock lock;
    private final SpringLensDataSource dataSource;
    private final Connection connection;
    private final Statement targetStatement;
    private final String sql;
    private final Map<String, Long> sqlBatchOccurrenceCounts;
    private final ObjectProvider<SqlExecutionListener> queryExecutionListenerProvider;

    static {
        INTERCEPTOR_METHOD_OPERATIONS = Map.ofEntries(
                Map.entry("execute", SqlOperation.EXECUTE),
                Map.entry("executeQuery", SqlOperation.EXECUTE),
                Map.entry("executeUpdate", SqlOperation.EXECUTE),
                Map.entry("executeLargeUpdate", SqlOperation.EXECUTE),
                Map.entry("executeBatch", SqlOperation.EXECUTE_BATCH),
                Map.entry("executeLargeBatch", SqlOperation.EXECUTE_BATCH),
                Map.entry("addBatch", SqlOperation.ADD_TO_BATCH),
                Map.entry("clearBatch", SqlOperation.CLEAR_BATCH)
        );
    }

    public SqlExecutionInterceptor(
            SpringLensDataSource dataSource,
            Connection connection,
            Statement targetStatement,
            String sql,
            ObjectProvider<SqlExecutionListener> queryExecutionListenerProvider) {
        this.lock = new ReentrantLock(true);
        this.dataSource = dataSource;
        this.connection = connection;
        this.targetStatement = targetStatement;
        this.sql = sql;
        this.sqlBatchOccurrenceCounts = new LinkedHashMap<>();
        this.queryExecutionListenerProvider = queryExecutionListenerProvider;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        String methodName = method.getName();
        SqlOperation operation = INTERCEPTOR_METHOD_OPERATIONS.get(methodName);

        if (operation == SqlOperation.CLEAR_BATCH) {
            return invokeAndClearSqlBatch(method, args);
        }

        String actualSql = args != null && args.length > 0 && args[0] instanceof String providedSql
                ? providedSql
                : this.sql;

        if (operation == SqlOperation.ADD_TO_BATCH) {
            return this.invokeAndIncrementOccurrenceCount(actualSql, method, args);
        }

        if (operation == SqlOperation.EXECUTE) {
            var sqlStatementEntry = new SqlStatementEntry(
                    actualSql,
                    1L,
                    SqlCategoryResolver.resolve(actualSql)
            );

            return this.executeWithSqlExecutionListener(
                    method,
                    args,
                    SqlExecutionType.SIMPLE,
                    () -> List.of(sqlStatementEntry),
                    false
            );

        } else if (operation == SqlOperation.EXECUTE_BATCH) {
            return this.executeWithSqlExecutionListener(
                    method,
                    args,
                    SqlExecutionType.BATCH,
                    this::drainSqlStatementEntries,
                    true
            );

        } else {
            return method.invoke(this.targetStatement, args);
        }
    }

    private Object invokeAndClearSqlBatch(Method method, Object[] args)
            throws InvocationTargetException, IllegalAccessException {
        this.lock.lock();
        try {
            Object result = method.invoke(this.targetStatement, args);
            this.sqlBatchOccurrenceCounts.clear();
            return result;
        } finally {
            this.lock.unlock();
        }
    }

    private Object invokeAndIncrementOccurrenceCount(String sqlStatement, Method method, Object[] args)
            throws InvocationTargetException, IllegalAccessException {
        this.lock.lock();
        try {
            Object result = method.invoke(this.targetStatement, args);
            this.sqlBatchOccurrenceCounts.merge(sqlStatement, 1L, Long::sum);
            return result;
        } finally {
            this.lock.unlock();
        }
    }

    private List<SqlStatementEntry> drainSqlStatementEntries() {
        var sqlStatementEntries = new ArrayList<SqlStatementEntry>(this.sqlBatchOccurrenceCounts.size());
        for (Map.Entry<String, Long> entry : this.sqlBatchOccurrenceCounts.entrySet()) {
            sqlStatementEntries.add(new SqlStatementEntry(
                    entry.getKey(),
                    entry.getValue(),
                    SqlCategoryResolver.resolve(entry.getKey())
            ));
        }

        this.sqlBatchOccurrenceCounts.clear();
        return sqlStatementEntries;
    }

    private Object executeWithSqlExecutionListener(
            Method method, Object[] args, SqlExecutionType sqlExecutionType,
            Supplier<List<SqlStatementEntry>> sqlStatementsSupplier,
            final boolean executeWithLock) throws Throwable {
        var sqlExecutionContext = new SqlExecutionContext(this.dataSource.getId(), this.connection, sqlExecutionType);
        this.awareBeforeSqlExecution(sqlExecutionContext);

        if (executeWithLock) {
            this.lock.lock();
        }

        AnchoredClock clock = null;
        try {
            clock = AnchoredClock.create();
            sqlExecutionContext.setStatements(sqlStatementsSupplier.get());
            return method.invoke(this.targetStatement, args);
        } catch (InvocationTargetException ex) {
            Throwable targetException = ex.getTargetException() != null ? ex.getTargetException() : ex;
            sqlExecutionContext.setError(targetException);
            throw targetException;
        } catch (Throwable throwable) {
            sqlExecutionContext.setError(throwable);
            throw throwable;
        } finally {
            if (executeWithLock) {
                this.lock.unlock();
            }

            if (clock != null) {
                sqlExecutionContext.setExecutedAt(clock.getStartTime());
                sqlExecutionContext.setDurationNanos(clock.getElapsedNanos());
            }

            this.awareAfterSqlExecution(sqlExecutionContext);
        }
    }

    private void awareBeforeSqlExecution(SqlExecutionContext sqlExecutionContext) {
        SafeListenerInvoker.orderedInvoke(
                this.queryExecutionListenerProvider,
                sqlExecutionContext,
                SqlExecutionListener::beforeExecute
        );
    }

    private void awareAfterSqlExecution(SqlExecutionContext sqlExecutionContext) {
        SafeListenerInvoker.orderedInvoke(
                this.queryExecutionListenerProvider,
                sqlExecutionContext,
                SqlExecutionListener::afterExecute
        );
    }

    public static Object wrap(SpringLensDataSource dataSource, Connection connection, Statement statement,
                              String sql, ObjectProvider<SqlExecutionListener> queryExecutionListenerProvider) {
        if (statement == null) {
            throw new IllegalArgumentException("The target Statement instance must not be null");
        }

        Set<Class<?>> interfaces = new LinkedHashSet<>();
        interfaces.add(Statement.class);

        if (statement instanceof CallableStatement) interfaces.add(CallableStatement.class);
        if (statement instanceof PreparedStatement) interfaces.add(PreparedStatement.class);

        Collections.addAll(interfaces, statement.getClass().getInterfaces());

        var readOnlyConnection = connection instanceof ReadOnlyConnectionDelegator
                ? connection
                : new ReadOnlyConnectionDelegator(connection);

        return Proxy.newProxyInstance(
                statement.getClass().getClassLoader(),
                interfaces.toArray(new Class<?>[0]),
                new SqlExecutionInterceptor(
                        dataSource,
                        readOnlyConnection,
                        statement,
                        sql,
                        queryExecutionListenerProvider
                )
        );
    }

    private enum SqlOperation {
        EXECUTE,
        EXECUTE_BATCH,
        ADD_TO_BATCH,
        CLEAR_BATCH
    }
}
