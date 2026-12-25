package com.sdlcpro.springlens.storage.transaction;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.exception.DataNotFoundException;
import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionInfo;
import com.sdlcpro.springlens.model.transaction.TransactionExecutionEvent;
import com.sdlcpro.springlens.model.transaction.TransactionInfo;
import com.sdlcpro.springlens.model.transaction.TransactionSummary;
import com.sdlcpro.springlens.query.Filter;
import com.sdlcpro.springlens.query.PageRequest;
import com.sdlcpro.springlens.query.PageResponse;
import com.sdlcpro.springlens.query.QueryExecutor;
import com.sdlcpro.springlens.repository.transaction.TransactionInfoRepository;
import com.sdlcpro.springlens.util.Preconditions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;

@SpringLensInternalComponent
public class InMemoryTransactionInfoRepository implements TransactionInfoRepository {
    private static final Logger logger = LoggerFactory.getLogger(InMemoryTransactionInfoRepository.class);

    private final int rootTxInfoCapacity;
    private final ReentrantLock lock;
    private final QueryExecutor<TransactionInfo> queryExecutor;
    private final QueryExecutor<SqlExecutionInfo> sqlExecutionQueryExecutor;
    private final QueryExecutor<TransactionExecutionEvent> transactionEventQueryExecutor;
    private final AtomicReference<TransactionSummary> transactionSummaryAtomicRef;

    private final ConcurrentLinkedDeque<TransactionInfo> rootTransactionInfos;
    private final ConcurrentMap<String, TransactionInfo> transactionInfoMap;
    private final ConcurrentMap<String, List<TransactionInfo>> childTransactionInfoMap;
    private final ConcurrentMap<String, List<SqlExecutionInfo>> sqlExecutionMap;
    private final ConcurrentMap<String, List<SqlExecutionInfo>> postTransactionSqlExecutionMap;
    private final ConcurrentMap<String, List<TransactionExecutionEvent>> transactionEventExecutionMap;

    public InMemoryTransactionInfoRepository(int rootTxInfoCapacity) {
        Preconditions.isTrue(rootTxInfoCapacity > 0, "Root transaction info capacity must be positive");
        this.rootTxInfoCapacity = rootTxInfoCapacity;
        this.lock = new ReentrantLock();
        this.queryExecutor = new QueryExecutor<>(TransactionInfo.class);
        this.sqlExecutionQueryExecutor = new QueryExecutor<>(SqlExecutionInfo.class);
        this.transactionEventQueryExecutor = new QueryExecutor<>(TransactionExecutionEvent.class);
        this.transactionSummaryAtomicRef = new AtomicReference<>(TransactionSummary.empty());
        this.rootTransactionInfos = new ConcurrentLinkedDeque<>();
        this.transactionInfoMap = new ConcurrentHashMap<>();
        this.childTransactionInfoMap = new ConcurrentHashMap<>();
        this.sqlExecutionMap = new ConcurrentHashMap<>();
        this.postTransactionSqlExecutionMap = new ConcurrentHashMap<>();
        this.transactionEventExecutionMap = new ConcurrentHashMap<>();
    }

    @Override
    public PageResponse<TransactionInfo> findAll(PageRequest pageRequest) {
        return this.findAll(Filter.UNFILTERED, pageRequest);
    }

    @Override
    public PageResponse<TransactionInfo> findAll(Filter filter, PageRequest pageRequest) {
        return this.queryExecutor.execute(this.rootTransactionInfos, filter, pageRequest);
    }

    @Override
    public void save(TransactionInfo transactionInfo) {
        Preconditions.requireNonNull(transactionInfo, "transactionInfo must not be null");

        this.lock.lock();
        try {
            if (this.transactionInfoMap.containsKey(transactionInfo.id())) {
                logger.debug("Skipping duplicate transaction info while saving, id: {}", transactionInfo.id());
                return;
            }

            String parentId = transactionInfo.parentId();
            if (parentId == null) {
                while (this.rootTransactionInfos.size() >= this.rootTxInfoCapacity) {
                    var removedInfo = this.rootTransactionInfos.removeFirst();
                    this.removeTransactionInfos(removedInfo.id());
                }

                this.rootTransactionInfos.addLast(transactionInfo);
            } else {
                if (!this.transactionInfoMap.containsKey(parentId)) {
                    logger.debug("Skipping orphan transaction info, id: {}, parent-id: {}", transactionInfo.id(), parentId);
                    return;
                }

                List<TransactionInfo> children = this.childTransactionInfoMap.computeIfAbsent(
                        parentId,
                        k -> new CopyOnWriteArrayList<>()
                );

                children.add(transactionInfo);
            }

            this.transactionInfoMap.put(transactionInfo.id(), transactionInfo);
        } finally {
            this.lock.unlock();
        }

        this.updateTransactionSummary(transactionInfo);
    }

    private void removeTransactionInfos(String transactionId) {
        if (transactionId == null) {
            return;
        }

        this.transactionInfoMap.remove(transactionId);
        this.sqlExecutionMap.remove(transactionId);
        this.postTransactionSqlExecutionMap.remove(transactionId);
        this.transactionEventExecutionMap.remove(transactionId);

        List<TransactionInfo> removedChildrenInfos = this.childTransactionInfoMap.remove(transactionId);
        if (removedChildrenInfos == null || removedChildrenInfos.isEmpty()) {
            return;
        }

        for (TransactionInfo info : removedChildrenInfos) {
            this.removeTransactionInfos(info.id());
        }
    }

    @Override
    public List<TransactionInfo> findAll() {
        return List.copyOf(this.rootTransactionInfos);
    }

    @Override
    public Optional<TransactionInfo> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(this.transactionInfoMap.get(id));
    }

    @Override
    public void deleteById(String s) {
        throw new UnsupportedOperationException("Deleting transaction info by ID is not supported");
    }

    @Override
    public long count() {
        return this.transactionInfoMap.size();
    }

    @Override
    public PageResponse<TransactionInfo> findChildTransactionInfos(String parentId, PageRequest pageRequest) {
        List<TransactionInfo> children = Optional.ofNullable(this.childTransactionInfoMap.get(parentId))
                .map(Collections::unmodifiableList)
                .orElseThrow(() -> new DataNotFoundException("No children transaction info found by parent id: %s".formatted(parentId)));

        return this.queryExecutor.execute(children, Filter.UNFILTERED, pageRequest);
    }

    @Override
    public PageResponse<SqlExecutionInfo> findSqlExecutionInfos(String id, boolean postTransaction, PageRequest pageRequest) {
        if (id == null) {
            return new PageResponse<>(List.of(), pageRequest, 0L);
        }

        return this.sqlExecutionQueryExecutor.execute(
                (postTransaction ? this.postTransactionSqlExecutionMap : this.sqlExecutionMap)
                        .getOrDefault(id, List.of()),
                Filter.UNFILTERED,
                pageRequest
        );
    }

    @Override
    public void saveSqlExecutionInfos(String transactionInfoId, List<SqlExecutionInfo> sqlExecutionInfos, boolean postTransactionExecution) {
        if (transactionInfoId == null || sqlExecutionInfos == null || sqlExecutionInfos.isEmpty()) {
            return;
        }

        if (this.transactionInfoMap.containsKey(transactionInfoId)) {
            (postTransactionExecution ? this.postTransactionSqlExecutionMap : this.sqlExecutionMap)
                    .put(transactionInfoId, sqlExecutionInfos);
        }
    }

    @Override
    public PageResponse<TransactionExecutionEvent> findTransactionExecutionEvents(String transactionInfoId, PageRequest pageRequest) {
        if (transactionInfoId == null) {
            return new PageResponse<>(List.of(), pageRequest, 0L);
        }

        return this.transactionEventQueryExecutor.execute(
                this.transactionEventExecutionMap.getOrDefault(transactionInfoId, List.of()),
                Filter.UNFILTERED,
                pageRequest
        );
    }

    @Override
    public void saveTransactionExecutionEvents(String transactionInfoId, List<TransactionExecutionEvent> transactionExecutionEvents) {
        if (transactionInfoId == null || transactionExecutionEvents == null || transactionExecutionEvents.isEmpty()) {
            return;
        }

        if (this.transactionInfoMap.containsKey(transactionInfoId)) {
            this.transactionEventExecutionMap.put(transactionInfoId, transactionExecutionEvents);
        }
    }

    @Override
    public TransactionSummary getTransactionSummary() {
        return this.transactionSummaryAtomicRef.get();
    }

    private void updateTransactionSummary(TransactionInfo transactionInfo) {
        this.transactionSummaryAtomicRef.updateAndGet(summary -> {
            var propagationDistribution = new HashMap<>(summary.propagationDistribution());
            propagationDistribution.merge(transactionInfo.propagation(), 1L, Long::sum);

            var isolationDistribution = new HashMap<>(summary.isolationDistribution());
            isolationDistribution.merge(transactionInfo.isolation(), 1L, Long::sum);

            var statusDistribution = new HashMap<>(summary.statusDistribution());
            statusDistribution.merge(transactionInfo.status(), 1L, Long::sum);

            return new TransactionSummary(
                    propagationDistribution,
                    isolationDistribution,
                    statusDistribution,
                    summary.totalReadOnlyCount() + (transactionInfo.readOnly() ? 1 : 0),
                    summary.totalTransactions() + 1
            );
        });
    }
}
