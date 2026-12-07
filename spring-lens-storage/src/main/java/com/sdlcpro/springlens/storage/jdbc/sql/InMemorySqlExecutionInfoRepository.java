package com.sdlcpro.springlens.storage.jdbc.sql;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionInfo;
import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionSummary;
import com.sdlcpro.springlens.model.jdbc.sql.SqlStatementEntry;
import com.sdlcpro.springlens.query.Filter;
import com.sdlcpro.springlens.query.PageRequest;
import com.sdlcpro.springlens.query.PageResponse;
import com.sdlcpro.springlens.query.QueryExecutor;
import com.sdlcpro.springlens.repository.jdbc.SqlExecutionInfoRepository;
import com.sdlcpro.springlens.util.Preconditions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;

@SpringLensInternalComponent
public class InMemorySqlExecutionInfoRepository implements SqlExecutionInfoRepository {
    private static final Logger logger = LoggerFactory.getLogger(InMemorySqlExecutionInfoRepository.class);

    private final ReentrantLock lock;
    private final int capacity;
    private final QueryExecutor<SqlExecutionInfo> queryExecutor;
    private final ConcurrentLinkedDeque<SqlExecutionInfo> sqlExecutionInfos;
    private final ConcurrentMap<String, SqlExecutionInfo> sqlExecutionInfoMap;
    private final AtomicReference<SqlExecutionSummary> sqlExecutionSummaryAtomicRef;

    public InMemorySqlExecutionInfoRepository(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be greater than zero");
        }

        this.lock = new ReentrantLock();
        this.capacity = capacity;
        this.queryExecutor = new QueryExecutor<>(SqlExecutionInfo.class);
        this.sqlExecutionInfos = new ConcurrentLinkedDeque<>();
        this.sqlExecutionInfoMap = new ConcurrentHashMap<>();
        this.sqlExecutionSummaryAtomicRef = new AtomicReference<>(SqlExecutionSummary.empty());
    }

    @Override
    public PageResponse<SqlExecutionInfo> findAll(PageRequest pageRequest) {
        return this.findAll(Filter.UNFILTERED, pageRequest);
    }

    @Override
    public PageResponse<SqlExecutionInfo> findAll(Filter filter, PageRequest pageRequest) {
        return this.queryExecutor.execute(this.sqlExecutionInfos, filter, pageRequest);
    }

    @Override
    public void save(SqlExecutionInfo sqlExecutionInfo) {
        Preconditions.requireNonNull(sqlExecutionInfo, "sqlExecutionInfo must not be null");

        this.lock.lock();
        try {
            if (this.sqlExecutionInfoMap.containsKey(sqlExecutionInfo.executionId())) {
                logger.debug("Duplicate SQL execution ID '{}' detected. Skipping SQL execution info storage",
                        sqlExecutionInfo.executionId());
                return;
            }

            while (this.sqlExecutionInfos.size() >= this.capacity) {
                var removedInfo = this.sqlExecutionInfos.removeFirst();
                this.sqlExecutionInfoMap.remove(removedInfo.executionId());
            }

            this.sqlExecutionInfoMap.put(sqlExecutionInfo.executionId(), sqlExecutionInfo);
            this.sqlExecutionInfos.addLast(sqlExecutionInfo);
        } finally {
            this.lock.unlock();
        }

        this.updateSqlExecutionSummary(sqlExecutionInfo);
    }

    @Override
    public List<SqlExecutionInfo> findAll() {
        return List.copyOf(this.sqlExecutionInfos);
    }

    @Override
    public Optional<SqlExecutionInfo> findById(String id) {
        return Optional.ofNullable(this.sqlExecutionInfoMap.get(id));
    }

    @Override
    public void deleteById(String s) {
        throw new UnsupportedOperationException("Deleting SQL execution info by ID is not supported");
    }

    @Override
    public long count() {
        return this.sqlExecutionInfos.size();
    }

    @Override
    public SqlExecutionSummary getSqlExecutionSummary() {
        return this.sqlExecutionSummaryAtomicRef.get();
    }

    private void updateSqlExecutionSummary(SqlExecutionInfo sqlExecutionInfo) {
        this.sqlExecutionSummaryAtomicRef.updateAndGet(summary -> {
            var categoryDistribution = new HashMap<>(summary.categoryDistribution());
            var executionTypeDistribution = new HashMap<>(summary.executionTypeDistribution());
            var executionStatusDistribution = new HashMap<>(summary.executionStatusDistribution());

            sqlExecutionInfo.statements().forEach(s -> categoryDistribution.merge(s.category(), 1L, Long::sum));
            executionTypeDistribution.merge(sqlExecutionInfo.executionType(), 1L, Long::sum);
            executionStatusDistribution.merge(sqlExecutionInfo.status(), 1L, Long::sum);

            long updatedExecutionCount = sqlExecutionInfo.statements()
                    .stream()
                    .map(SqlStatementEntry::occurrenceCount)
                    .reduce(summary.totalSqlExecutions(), Long::sum);

            return new SqlExecutionSummary(
                    updatedExecutionCount,
                    categoryDistribution,
                    executionTypeDistribution,
                    executionStatusDistribution,
                    summary.totalExecutionDurationNanos() + sqlExecutionInfo.durationNanos(),
                    Long.max(summary.maxExecutionDurationNanos(), sqlExecutionInfo.durationNanos())
            );
        });
    }
}
