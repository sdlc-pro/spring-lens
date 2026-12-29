package com.sdlcpro.springlens.insight.transaction;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.insight.jdbc.interception.ConnectionLifecycleContext;
import com.sdlcpro.springlens.insight.jdbc.interception.ConnectionLifecycleListener;
import com.sdlcpro.springlens.insight.util.SafeListenerInvoker;
import com.sdlcpro.springlens.listener.jdbc.SqlExecutionInfoCollectionListener;
import com.sdlcpro.springlens.listener.transaction.TransactionInfoCollectionListener;
import com.sdlcpro.springlens.model.ErrorInfo;
import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionInfo;
import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionType;
import com.sdlcpro.springlens.model.jdbc.sql.SqlStatementEntry;
import com.sdlcpro.springlens.model.transaction.*;
import com.sdlcpro.springlens.time.AnchoredClock;
import com.sdlcpro.springlens.util.ExceptionUtils;
import com.sdlcpro.springlens.util.ExecutionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.TransactionDefinition;

import java.sql.Connection;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

@SpringLensInternalComponent
public final class TransactionInfoCollector implements TransactionPhaseListener, ConnectionLifecycleListener,
        SqlExecutionInfoCollectionListener {
    private static final Logger logger = LoggerFactory.getLogger(TransactionInfoCollector.class);

    private static final ThreadLocal<Deque<TransactionInfoBuilder>> txInfoBuilderLocal = new ThreadLocal<>();
    private static final ThreadLocal<Deque<TransactionInfoBuilder>> completedTxInfoBuilderLocal = new ThreadLocal<>();
    private static final ThreadLocal<Set<Connection>> connectionLocal = new ThreadLocal<>();
    private static final ThreadLocal<AtomicInteger> eventSequenceCounterLocal = new ThreadLocal<>();
    private static final ThreadLocal<List<TransactionExecutionEvent>> txExecutionEventLocal = new ThreadLocal<>();

    private final ObjectProvider<TransactionInfoCollectionListener> transactionInfoCollectionListenerProvider;

    public TransactionInfoCollector(
            ObjectProvider<TransactionInfoCollectionListener> transactionInfoCollectionListenerProvider) {
        this.transactionInfoCollectionListenerProvider = transactionInfoCollectionListenerProvider;
    }

    @Override
    public void beforeBegin(TransactionDefinition definition) {
        var parent = currentTxInfoBuilder()
                .orElse(null);
        var builder = new TransactionInfoBuilder(parent, definition);
        trackTxInfoBuilder(builder);
        logger.debug(
                "Transaction prepared for transactionName '{}' with propagation '{}' isolation '{}'",
                builder.transactionName(),
                builder.propagationBehavior(),
                builder.isolationLevel()
        );
    }

    @Override
    public void afterBegin(Throwable throwable) {
        currentTxInfoBuilder().ifPresent(builder -> this.performTransactionBegin(builder, throwable));
    }

    private void performTransactionBegin(TransactionInfoBuilder builder, Throwable throwable) {
        if (builder.beginTransaction()) {
            if (throwable != null) {
                this.completeWithExecutionStatus(TransactionExecutionStatus.ERRORED, throwable);
                logger.debug(
                        "Transaction '{}' execution failed to start, Ex: {}",
                        builder.transactionName(),
                        throwable.getMessage()
                );
            } else {
                logger.debug(
                        "Transaction '{}' started with propagation '{}' isolation '{}'",
                        builder.transactionName(),
                        builder.propagationBehavior(),
                        builder.isolationLevel()
                );
            }

            var description = generateTransactionStartedDescription(builder, throwable);
            appendTransactionExecutionEvent(new TransactionExecutionEvent(
                    nextEventSequence(),
                    builder.clock().getStartTime(),
                    0L,
                    TransactionEventType.TRANSACTION_STARTED,
                    description
            ));
        }
    }

    private String generateTransactionStartedDescription(TransactionInfoBuilder builder, Throwable throwable) {
        var description = new StringBuilder(throwable == null
                ? "Transaction execution started "
                : "Transaction execution failed to start "
        );

        description.append("[name=")
                .append(builder.transactionName())
                .append(", propagation=")
                .append(builder.propagationBehavior());

        if (throwable != null) {
            description.append(", error=")
                    .append(ExceptionUtils.getErrorType(throwable));
        }

        return description.append("]").toString();
    }

    @Override
    public void afterComplete(TransactionExecutionStatus status, Throwable throwable) {
        this.completeWithExecutionStatus(status, throwable);
    }

    @Override
    public void onSqlExecutionInfoCollected(SqlExecutionInfo sqlExecutionInfo) {
        currentTxInfoBuilder()
                .ifPresent(builder -> this.trackSqlExecutionForCurrentTransaction(builder, sqlExecutionInfo));
    }

    private void trackSqlExecutionForCurrentTransaction(TransactionInfoBuilder builder, SqlExecutionInfo sqlExecutionInfo) {
        builder.addSqlExecutionInfo(sqlExecutionInfo);

        String description = this.generateSqlExecutionDescription(sqlExecutionInfo);
        appendTransactionExecutionEvent(new TransactionExecutionEvent(
                nextEventSequence(),
                sqlExecutionInfo.executedAt(),
                sqlExecutionInfo.durationNanos(),
                TransactionEventType.EXECUTED_SQL,
                description
        ));
    }

    private String generateSqlExecutionDescription(SqlExecutionInfo sqlExecutionInfo) {
        SqlExecutionType executionType = sqlExecutionInfo.executionType();
        var description = new StringBuilder("Executed ")
                .append(executionType)
                .append(" SQL with [status=")
                .append(sqlExecutionInfo.status());

        ErrorInfo error = sqlExecutionInfo.error();
        if (error != null) {
            description.append(", error=")
                    .append(error.type());
        }

        List<SqlStatementEntry> statements = sqlExecutionInfo.statements();
        description.append(", statements=")
                .append(statements.size());

        if (executionType == SqlExecutionType.SIMPLE && statements.size() == 1) {
            description.append(", category=")
                    .append(statements.get(0).category());
        }

        return description.append("]").toString();
    }

    @Override
    public void onConnectionAcquired(ConnectionLifecycleContext context) {
        if (context == null) {
            return;
        }

        if (hasActiveTransaction()) {
            var connection = context.getConnection();
            var connectionIdentity = System.identityHashCode(connection);
            if (bindConnection(connection)) {
                var description = "Database connection acquired [connectionId=%d, datasourceId=%s]"
                        .formatted(connectionIdentity, context.getDataSource().getId());

                appendTransactionExecutionEvent(new TransactionExecutionEvent(
                        nextEventSequence(),
                        context.getAcquiredAt(),
                        0L,
                        TransactionEventType.CONNECTION_ACQUIRED,
                        description
                ));

                logger.debug("Connection '{}' bind into the transaction execution", connectionIdentity);
            }
        }
    }

    @Override
    public void onConnectionReleased(ConnectionLifecycleContext context) {
        if (context == null) {
            return;
        }

        if (hasActiveConnection()) {
            var connection = context.getConnection();
            var connectionIdentity = System.identityHashCode(connection);
            if (unbindConnection(context.getConnection())) {
                var description = "Database connection released [connectionId=%d, datasourceId=%s]"
                        .formatted(connectionIdentity, context.getDataSource().getId());

                appendTransactionExecutionEvent(new TransactionExecutionEvent(
                        nextEventSequence(),
                        context.getAcquiredAt().plusNanos(context.getDurationNanos()),
                        context.getDurationNanos(),
                        TransactionEventType.CONNECTION_RELEASED,
                        description
                ));

                logger.debug("Connection '{}' unbind from transaction execution", connectionIdentity);
            }

            this.finishWaitingMostParentTransaction();
        }
    }

    private void finishWaitingMostParentTransaction() {
        if (hasActiveConnection()) {
            return;
        }

        var optionalBuilder = currentTxInfoBuilder();
        if (optionalBuilder.isEmpty()) {
            return;
        }

        var builder = optionalBuilder.get();
        if (builder.isRootTxInfoBuilder()) {
            this.finish(builder);
        }
    }

    private void completeWithExecutionStatus(TransactionExecutionStatus status, Throwable throwable) {
        var optionalBuilder = currentTxInfoBuilder();
        if (optionalBuilder.isEmpty()) {
            logger.debug("Transaction completion found but no TransactionInfoBuilder tracked for this");
            return;
        }

        var builder = optionalBuilder.get();
        if (builder.completeTransaction(status, throwable)) {
            logger.debug(
                    "Transaction completed for transactionName '{}' with execution status '{}'",
                    builder.transactionName(),
                    builder.status()
            );
        }


        var description = generateTransactionCompletedDescription(status, throwable);
        appendTransactionExecutionEvent(new TransactionExecutionEvent(
                nextEventSequence(),
                builder.clock().getStartTime().plusNanos(builder.clock().getElapsedNanos()),
                builder.clock().getElapsedNanos(),
                resolveTransactionExecutionEvent(status),
                description
        ));

        if (hasActiveConnection() && builder.isRootTxInfoBuilder()) {
            return;
        }

        this.finish(builder);
    }

    private String generateTransactionCompletedDescription(TransactionExecutionStatus status, Throwable throwable) {
        var description = new StringBuilder("Transaction execution completed with [status=")
                .append(status);

        if (throwable != null) {
            description.append(", error=")
                    .append(ExceptionUtils.getErrorType(throwable));
        }

        return description.append("]")
                .toString();
    }

    private static TransactionEventType resolveTransactionExecutionEvent(TransactionExecutionStatus status) {
        if (TransactionExecutionStatus.COMMITTED == status) {
            return TransactionEventType.TRANSACTION_COMMITTED;
        } else if (TransactionExecutionStatus.ROLLED_BACK == status) {
            return TransactionEventType.TRANSACTION_ROLLED_BACK;
        } else if (TransactionExecutionStatus.ERRORED == status) {
            return TransactionEventType.TRANSACTION_ERRORED;
        } else {
            return TransactionEventType.UNKNOWN;
        }
    }

    private void finish(TransactionInfoBuilder builder) {
        if (builder == null
                || !builder.isCompleted()
                || !currentTxInfoBuilder().map(b -> builder == b).orElse(Boolean.FALSE)) {
            return;
        }

        var completedBuilder = popTxInfoBuilder();
        if (completedTxInfoBuilderLocal.get() == null) {
            completedTxInfoBuilderLocal.set(new ArrayDeque<>());
        }

        completedTxInfoBuilderLocal.get().push(completedBuilder);

        if (completedBuilder.isRootTxInfoBuilder()) {
            this.awareTransactionInfos();
            this.awarePostTransactionSqlInfos(completedBuilder);
            this.awareTransactionEvents(builder);
            clean();
        }
    }

    private void awareTransactionInfos() {
        var builders = completedTxInfoBuilderLocal.get();
        if (builders == null) {
            return;
        }

        while (!builders.isEmpty()) {
            TransactionInfoBuilder builder = builders.pop();
            TransactionInfo transactionInfo = builder.build();

            SafeListenerInvoker.orderedInvoke(
                    this.transactionInfoCollectionListenerProvider,
                    transactionInfo,
                    TransactionInfoCollectionListener::onTransactionInfoCollected
            );

            SafeListenerInvoker.orderedInvoke(
                    transactionInfoCollectionListenerProvider,
                    transactionInfo.id(),
                    builder.sqlExecutionInfos(),
                    false,
                    TransactionInfoCollectionListener::onSqlExecutionAssociated
            );
        }
    }

    private void awarePostTransactionSqlInfos(TransactionInfoBuilder builder) {
        SafeListenerInvoker.orderedInvoke(
                transactionInfoCollectionListenerProvider,
                builder.id(),
                builder.postTxSqlExecutionInfos(),
                true,
                TransactionInfoCollectionListener::onSqlExecutionAssociated
        );
    }

    private void awareTransactionEvents(TransactionInfoBuilder builder) {
        SafeListenerInvoker.orderedInvoke(
                this.transactionInfoCollectionListenerProvider,
                builder.id(),
                Collections.unmodifiableList(txExecutionEventLocal.get()),
                TransactionInfoCollectionListener::onTransactionEventsCollected
        );
    }

    private static void trackTxInfoBuilder(TransactionInfoBuilder builder) {
        if (txInfoBuilderLocal.get() == null) {
            txInfoBuilderLocal.set(new ArrayDeque<>());
        }

        txInfoBuilderLocal.get().push(builder);
    }

    private static TransactionInfoBuilder popTxInfoBuilder() {
        return txInfoBuilderLocal.get().pop();
    }

    private static Optional<TransactionInfoBuilder> currentTxInfoBuilder() {
        return Optional.ofNullable(txInfoBuilderLocal.get())
                .map(Deque::peek);
    }

    private static void clean() {
        txInfoBuilderLocal.remove();
        completedTxInfoBuilderLocal.remove();
        connectionLocal.remove();
        eventSequenceCounterLocal.remove();
        txExecutionEventLocal.remove();
    }

    private static boolean hasActiveTransaction() {
        return currentTxInfoBuilder()
                .isPresent();
    }

    private static boolean bindConnection(Connection connection) {
        if (connection == null) {
            return false;
        }

        if (connectionLocal.get() == null) {
            connectionLocal.set(Collections.newSetFromMap(new IdentityHashMap<>()));
        }

        return connectionLocal.get().add(connection);
    }

    private static boolean unbindConnection(Connection connection) {
        if (connection == null) {
            return false;
        }

        return connectionLocal.get()
                .remove(connection);
    }

    private static boolean hasActiveConnection() {
        return !connectionLocal.get()
                .isEmpty();
    }

    private static void appendTransactionExecutionEvent(TransactionExecutionEvent transactionExecutionEvent) {
        if (txExecutionEventLocal.get() == null) {
            txExecutionEventLocal.set(new ArrayList<>());
        }

        txExecutionEventLocal.get().add(transactionExecutionEvent);
    }

    private static int nextEventSequence() {
        if (eventSequenceCounterLocal.get() == null) {
            eventSequenceCounterLocal.set(new AtomicInteger(0));
        }

        return eventSequenceCounterLocal.get().incrementAndGet();
    }

    private static class TransactionInfoBuilder {
        private final TransactionDefinition definition;
        private final String id;
        private final String parentId;
        private final String transactionName;
        private final PropagationBehavior propagation;
        private final IsolationLevel isolation;
        private final boolean readOnly;
        private final String executedThread;
        private final List<SqlExecutionInfo> sqlExecutionInfos;
        private final List<SqlExecutionInfo> postTxSqlExecutionInfos;
        private AnchoredClock clock;
        private Instant startAt;
        private long durationNanos;
        private TransactionExecutionStatus status;
        private Throwable error;

        public TransactionInfoBuilder(TransactionInfoBuilder parent, TransactionDefinition definition) {
            this.id = TransactionInfoIdGenerator.getDefaultInstance().generate();
            this.definition = definition;
            this.parentId = parent != null ? parent.id : null;
            this.transactionName = extractTransactionMethod(definition);
            this.propagation = PropagationBehavior.from(definition.getPropagationBehavior());
            this.isolation = IsolationLevel.from(definition.getIsolationLevel());
            this.readOnly = definition.isReadOnly();
            this.executedThread = ExecutionUtils.currentThreadLabel();
            this.sqlExecutionInfos = new ArrayList<>();
            this.postTxSqlExecutionInfos = new ArrayList<>();
        }

        public TransactionDefinition definition() {
            return this.definition;
        }

        public String id() {
            return this.id;
        }

        public String transactionName() {
            return this.transactionName;
        }

        public PropagationBehavior propagationBehavior() {
            return this.propagation;
        }

        public IsolationLevel isolationLevel() {
            return this.isolation;
        }

        public void addSqlExecutionInfo(SqlExecutionInfo sqlExecutionInfo) {
            (this.isCompleted() ? this.postTxSqlExecutionInfos : this.sqlExecutionInfos).add(sqlExecutionInfo);
        }

        public List<SqlExecutionInfo> sqlExecutionInfos() {
            return Collections.unmodifiableList(this.sqlExecutionInfos);
        }

        public List<SqlExecutionInfo> postTxSqlExecutionInfos() {
            return Collections.unmodifiableList(this.postTxSqlExecutionInfos);
        }

        public boolean isRootTxInfoBuilder() {
            return parentId == null;
        }

        public boolean beginTransaction() {
            if (this.clock != null || this.status != null) {
                return false;
            }

            this.clock = AnchoredClock.create();
            return true;
        }

        public AnchoredClock clock() {
            return this.clock;
        }

        public boolean isCompleted() {
            return status != null;
        }

        public boolean completeTransaction(TransactionExecutionStatus status, Throwable error) {
            if (this.status != null) {
                return false;
            }

            this.status = status;
            this.error = error;
            if (this.clock != null) {
                this.startAt = this.clock.getStartTime();
                this.durationNanos = this.clock.getElapsedNanos();
            }
            return true;
        }

        public TransactionExecutionStatus status() {
            return this.status;
        }

        private static String extractTransactionMethod(TransactionDefinition definition) {
            String txName = definition.getName();
            if (txName == null || txName.isBlank()) {
                return "anonymous";
            }
            String[] strings = txName.split("\\.");
            int len = strings.length;
            return len < 2 ? "anonymous" : strings[len - 2] + "." + strings[strings.length - 1];
        }

        public TransactionInfo build() {
            ErrorInfo error = ExceptionUtils.resolveErrorInfo(this.error);
            return new TransactionInfo(
                    this.id,
                    this.parentId,
                    this.transactionName,
                    this.propagation,
                    this.isolation,
                    this.readOnly,
                    this.executedThread,
                    this.startAt,
                    this.durationNanos,
                    this.status,
                    error
            );
        }
    }
}
