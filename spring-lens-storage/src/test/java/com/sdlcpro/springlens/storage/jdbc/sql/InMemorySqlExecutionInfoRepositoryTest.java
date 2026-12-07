package com.sdlcpro.springlens.storage.jdbc.sql;

import com.sdlcpro.springlens.model.jdbc.sql.*;
import com.sdlcpro.springlens.query.Filter;
import com.sdlcpro.springlens.query.PageRequest;
import com.sdlcpro.springlens.query.Sort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InMemorySqlExecutionInfoRepositoryTest {
    private static final String DATA_SOURCE_ID = "data-source-1";
    private static final String EXECUTED_THREAD = "test-thread";
    private static final Instant EXECUTED_AT = Instant.parse("2026-12-04T10:00:00Z");

    private static final int DEFAULT_CAPACITY = 10;

    private InMemorySqlExecutionInfoRepository repository;

    @BeforeEach
    void setUp() {
        this.repository = new InMemorySqlExecutionInfoRepository(DEFAULT_CAPACITY);
    }

    @Test
    void shouldCreateRepositoryWithValidCapacity() {
        assertThat(repository).isNotNull();
        assertThat(repository.count()).isZero();
        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    void shouldThrowExceptionWhenCapacityIsZero() {
        assertThatThrownBy(() -> new InMemorySqlExecutionInfoRepository(0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldThrowExceptionWhenCapacityIsNegative() {
        assertThatThrownBy(() -> new InMemorySqlExecutionInfoRepository(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldSaveSqlExecutionInfo() {
        var info = createSimpleExecution(
                "execution-1",
                SqlCategory.SELECT,
                "SELECT * FROM users",
                100
        );

        repository.save(info);

        assertThat(repository.count()).isEqualTo(1);
        assertThat(repository.findById("execution-1")).contains(info);
    }

    @Test
    void shouldSaveMultipleSqlExecutionInfos() {
        var select = createSimpleExecution(
                "execution-1",
                SqlCategory.SELECT,
                "SELECT * FROM users",
                100
        );

        var insert = createSimpleExecution(
                "execution-2",
                SqlCategory.INSERT,
                "INSERT INTO users (name) VALUES (?)",
                200
        );

        var update = createSimpleExecution(
                "execution-3",
                SqlCategory.UPDATE,
                "UPDATE users SET name = ? WHERE id = ?",
                300
        );

        repository.save(select);
        repository.save(insert);
        repository.save(update);

        assertThat(repository.findAll()).containsExactly(select, insert, update);
    }

    @Test
    void shouldIgnoreDuplicateExecutionId() {
        var original = createSimpleExecution(
                "execution-1",
                SqlCategory.SELECT,
                "SELECT * FROM users",
                100
        );

        var duplicate = createBatchExecution(
                "execution-1",
                5,
                500
        );

        repository.save(original);
        repository.save(duplicate);

        assertThat(repository.count()).isEqualTo(1);
        assertThat(repository.findAll()).containsExactly(original);
        assertThat(repository.findById("execution-1")).contains(original);

        assertThat(repository.getSqlExecutionSummary().totalSqlExecutions()).isEqualTo(1);
    }

    @Test
    void shouldRejectNullSqlExecutionInfo() {
        assertThatThrownBy(() -> repository.save(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldEvictOldestEntryWhenCapacityIsReached() {
        var repository = new InMemorySqlExecutionInfoRepository(3);

        var first = createSimpleExecution(
                "execution-1", SqlCategory.SELECT,
                "SELECT * FROM users", 100
        );

        var second = createSimpleExecution(
                "execution-2", SqlCategory.INSERT,
                "INSERT INTO users (name) VALUES (?)", 200
        );

        var third = createSimpleExecution(
                "execution-3", SqlCategory.UPDATE,
                "UPDATE users SET name = ? WHERE id = ?", 300
        );

        var fourth = createSimpleExecution(
                "execution-4", SqlCategory.DELETE,
                "DELETE FROM users WHERE id = ?", 400
        );

        repository.save(first);
        repository.save(second);
        repository.save(third);
        repository.save(fourth);

        assertThat(repository.count()).isEqualTo(3);
        assertThat(repository.findAll()).containsExactly(second, third, fourth);
    }

    @Test
    void shouldRemoveEvictedEntryFromIdMap() {
        var repository = new InMemorySqlExecutionInfoRepository(2);

        repository.save(createSimpleExecution(
                "execution-1", SqlCategory.SELECT,
                "SELECT * FROM users", 100
        ));

        repository.save(createSimpleExecution(
                "execution-2", SqlCategory.INSERT,
                "INSERT INTO users (name) VALUES (?)", 200
        ));

        repository.save(createSimpleExecution(
                "execution-3", SqlCategory.UPDATE,
                "UPDATE users SET name = ? WHERE id = ?", 300
        ));

        assertThat(repository.findById("execution-1")).isEmpty();
        assertThat(repository.findById("execution-2")).isPresent();
        assertThat(repository.findById("execution-3")).isPresent();
    }

    @Test
    void shouldMaintainCapacityAfterMultipleEvictions() {
        var repository = new InMemorySqlExecutionInfoRepository(3);

        for (int i = 1; i <= 20; i++) {
            repository.save(createSimpleExecution(
                    "execution-" + i,
                    SqlCategory.SELECT,
                    "SELECT * FROM users",
                    100
            ));
        }

        assertThat(repository.count()).isEqualTo(3);
        assertThat(repository.findAll())
                .extracting(SqlExecutionInfo::executionId)
                .containsExactly("execution-18", "execution-19", "execution-20");
    }

    @Test
    void shouldFindExistingEntryById() {
        var info = createSimpleExecution(
                "execution-1",
                SqlCategory.SELECT,
                "SELECT * FROM users",
                100
        );

        repository.save(info);

        assertThat(repository.findById("execution-1")).contains(info);
    }

    @Test
    void shouldReturnEmptyWhenEntryDoesNotExist() {
        assertThat(repository.findById("unknown-id")).isEmpty();
    }

    @Test
    void shouldReturnAllEntriesInInsertionOrder() {
        var first = createSimpleExecution(
                "execution-1", SqlCategory.SELECT,
                "SELECT * FROM users", 100
        );

        var second = createSimpleExecution(
                "execution-2", SqlCategory.INSERT,
                "INSERT INTO users (name) VALUES (?)", 200
        );

        var third = createSimpleExecution(
                "execution-3", SqlCategory.DELETE,
                "DELETE FROM users WHERE id = ?", 300
        );

        repository.save(first);
        repository.save(second);
        repository.save(third);

        assertThat(repository.findAll()).containsExactly(first, second, third);
    }

    @Test
    void shouldReturnImmutableSnapshotFromFindAll() {
        repository.save(createSimpleExecution(
                "execution-1", SqlCategory.SELECT,
                "SELECT * FROM users", 100
        ));

        var result = repository.findAll();

        assertThatThrownBy(() ->
                result.add(createSimpleExecution(
                        "execution-2", SqlCategory.SELECT,
                        "SELECT * FROM users", 100
                ))
        ).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldReturnFirstPage() {
        var first = createSimpleExecution(
                "execution-1", SqlCategory.SELECT,
                "SELECT * FROM users", 100
        );

        var second = createSimpleExecution(
                "execution-2", SqlCategory.INSERT,
                "INSERT INTO users (name) VALUES (?)", 200
        );

        var third = createSimpleExecution(
                "execution-3", SqlCategory.UPDATE,
                "UPDATE users SET name = ? WHERE id = ?", 300
        );

        repository.save(first);
        repository.save(second);
        repository.save(third);

        var response = repository.findAll(
                Filter.UNFILTERED,
                new PageRequest(0, 2, Sort.unsorted())
        );

        assertThat(response.getContent()).containsExactly(first, second);
        assertThat(response.getTotalElements()).isEqualTo(3);
        assertThat(response.getTotalPages()).isEqualTo(2);
        assertThat(response.getPageNumber()).isZero();
        assertThat(response.getPageSize()).isEqualTo(2);
        assertThat(response.hasNext()).isTrue();
        assertThat(response.hasPrevious()).isFalse();
    }

    @Test
    void shouldReturnSecondPage() {
        var first = createSimpleExecution(
                "execution-1", SqlCategory.SELECT,
                "SELECT * FROM users", 100
        );

        var second = createSimpleExecution(
                "execution-2", SqlCategory.INSERT,
                "INSERT INTO users (name) VALUES (?)", 200
        );

        var third = createSimpleExecution(
                "execution-3", SqlCategory.UPDATE,
                "UPDATE users SET name = ? WHERE id = ?", 300
        );

        repository.save(first);
        repository.save(second);
        repository.save(third);

        var response = repository.findAll(
                Filter.UNFILTERED,
                new PageRequest(1, 2, Sort.unsorted())
        );

        assertThat(response.getContent()).containsExactly(third);
        assertThat(response.getTotalElements()).isEqualTo(3);
        assertThat(response.hasPrevious()).isTrue();
        assertThat(response.hasNext()).isFalse();
    }

    @Test
    void shouldReturnEmptyContentWhenPageIsOutOfRange() {
        repository.save(createSimpleExecution(
                "execution-1", SqlCategory.SELECT,
                "SELECT * FROM users", 100
        ));

        var response = repository.findAll(
                Filter.UNFILTERED,
                new PageRequest(5, 10, Sort.unsorted())
        );

        assertThat(response.getContent()).isEmpty();
        assertThat(response.getTotalElements()).isEqualTo(1);
    }

    @Test
    void shouldThrowUnsupportedOperationExceptionWhenDeletingById() {
        assertThatThrownBy(() -> repository.deleteById("execution-1"))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessage(
                        "Deleting SQL execution info by ID is not supported"
                );
    }

    @Test
    void shouldReturnEmptySummaryInitially() {
        var summary = repository.getSqlExecutionSummary();

        assertThat(summary.totalSqlExecutions()).isZero();
        assertThat(summary.totalExecutionDurationNanos()).isZero();
        assertThat(summary.maxExecutionDurationNanos()).isZero();
        assertThat(summary.categoryDistribution()).isEmpty();
        assertThat(summary.executionTypeDistribution()).isEmpty();
        assertThat(summary.executionStatusDistribution()).isEmpty();
    }

    @Test
    void shouldUpdateSummaryForSimpleSelectExecution() {
        repository.save(createSimpleExecution(
                "execution-1",
                SqlCategory.SELECT,
                "SELECT * FROM users",
                100
        ));

        var summary = repository.getSqlExecutionSummary();

        assertThat(summary.totalSqlExecutions()).isEqualTo(1);
        assertThat(summary.categoryDistribution())
                .containsEntry(SqlCategory.SELECT, 1L);
        assertThat(summary.executionTypeDistribution())
                .containsEntry(SqlExecutionType.SIMPLE, 1L);
        assertThat(summary.executionStatusDistribution())
                .containsEntry(SqlExecutionStatus.SUCCESS, 1L);
        assertThat(summary.totalExecutionDurationNanos()).isEqualTo(100);
        assertThat(summary.maxExecutionDurationNanos()).isEqualTo(100);
    }

    @Test
    void shouldUpdateSummaryForBatchUpdateExecution() {
        repository.save(createBatchExecution(
                "execution-1",
                5,
                500
        ));

        var summary = repository.getSqlExecutionSummary();

        assertThat(summary.totalSqlExecutions()).isEqualTo(5);
        assertThat(summary.categoryDistribution())
                .containsEntry(SqlCategory.UPDATE, 1L);
        assertThat(summary.executionTypeDistribution())
                .containsEntry(SqlExecutionType.BATCH, 1L);
        assertThat(summary.executionStatusDistribution())
                .containsEntry(SqlExecutionStatus.SUCCESS, 1L);
        assertThat(summary.totalExecutionDurationNanos()).isEqualTo(500);
        assertThat(summary.maxExecutionDurationNanos()).isEqualTo(500);
    }

    @Test
    void shouldAccumulateSummaryAcrossDifferentSqlExecutions() {
        repository.save(createSimpleExecution(
                "execution-1",
                SqlCategory.SELECT,
                "SELECT * FROM users",
                100
        ));

        repository.save(createSimpleExecution(
                "execution-2",
                SqlCategory.INSERT,
                "INSERT INTO users (name) VALUES (?)",
                200
        ));

        repository.save(createBatchExecution(
                "execution-3",
                5,
                500
        ));

        repository.save(createSimpleExecution(
                "execution-4",
                SqlCategory.DELETE,
                "DELETE FROM users WHERE id = ?",
                300
        ));

        var summary = repository.getSqlExecutionSummary();

        assertThat(summary.totalSqlExecutions()).isEqualTo(8);

        assertThat(summary.categoryDistribution())
                .containsEntry(SqlCategory.SELECT, 1L)
                .containsEntry(SqlCategory.INSERT, 1L)
                .containsEntry(SqlCategory.UPDATE, 1L)
                .containsEntry(SqlCategory.DELETE, 1L);

        assertThat(summary.executionTypeDistribution())
                .containsEntry(SqlExecutionType.SIMPLE, 3L)
                .containsEntry(SqlExecutionType.BATCH, 1L);

        assertThat(summary.executionStatusDistribution())
                .containsEntry(SqlExecutionStatus.SUCCESS, 4L);

        assertThat(summary.totalExecutionDurationNanos()).isEqualTo(1100);
        assertThat(summary.maxExecutionDurationNanos()).isEqualTo(500);
    }

    @Test
    void shouldKeepSummaryCumulativeAfterEviction() {
        var repository = new InMemorySqlExecutionInfoRepository(2);

        repository.save(createSimpleExecution(
                "execution-1", SqlCategory.SELECT,
                "SELECT * FROM users", 100
        ));

        repository.save(createBatchExecution(
                "execution-2",
                5, 200
        ));

        repository.save(createSimpleExecution(
                "execution-3", SqlCategory.DELETE,
                "DELETE FROM users WHERE id = ?", 300
        ));

        var summary = repository.getSqlExecutionSummary();

        assertThat(repository.count()).isEqualTo(2);
        assertThat(summary.totalSqlExecutions()).isEqualTo(7);
        assertThat(summary.totalExecutionDurationNanos()).isEqualTo(600);
        assertThat(summary.maxExecutionDurationNanos()).isEqualTo(300);

        assertThat(summary.categoryDistribution())
                .containsEntry(SqlCategory.SELECT, 1L)
                .containsEntry(SqlCategory.UPDATE, 1L)
                .containsEntry(SqlCategory.DELETE, 1L);
    }

    @Test
    @Timeout(value = 20)
    void shouldSaveConcurrentUniqueEntriesWithoutLosingData() throws Exception {
        int threadCount = 8;
        int entriesPerThread = 250;
        int totalEntries = threadCount * entriesPerThread;

        var repository = new InMemorySqlExecutionInfoRepository(totalEntries);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int thread = 0; thread < threadCount; thread++) {
                int threadId = thread;

                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();

                    for (int i = 0; i < entriesPerThread; i++) {
                        repository.save(createSimpleExecution(
                                "execution-" + threadId + "-" + i,
                                SqlCategory.SELECT,
                                "SELECT * FROM users",
                                100
                        ));
                    }

                    return null;
                }));
            }

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            for (Future<?> future : futures) {
                future.get(10, TimeUnit.SECONDS);
            }
        } finally {
            executor.shutdownNow();
        }

        assertThat(repository.count()).isEqualTo(totalEntries);
        assertThat(repository.findAll()).hasSize(totalEntries);

        assertThat(repository.findAll())
                .extracting(SqlExecutionInfo::executionId)
                .doesNotHaveDuplicates();

        assertThat(repository.getSqlExecutionSummary().totalSqlExecutions())
                .isEqualTo(totalEntries);

        for (SqlExecutionInfo info : repository.findAll()) {
            assertThat(repository.findById(info.executionId()))
                    .contains(info);
        }
    }

    @Test
    @Timeout(value = 20)
    void shouldStoreOnlyOneEntryWhenMultipleThreadsSaveSameExecutionId() throws Exception {
        int threadCount = 16;

        var repository = new InMemorySqlExecutionInfoRepository(100);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threadCount; i++) {
                int index = i;

                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();

                    repository.save(createBatchExecution(
                            "shared-execution-id",
                            index + 1,
                            100
                    ));

                    return null;
                }));
            }

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            for (Future<?> future : futures) {
                future.get(10, TimeUnit.SECONDS);
            }
        } finally {
            executor.shutdownNow();
        }

        assertThat(repository.count()).isEqualTo(1);
        assertThat(repository.findAll()).hasSize(1);

        var storedInfo = repository.findById("shared-execution-id")
                .orElseThrow();

        assertThat(repository.findAll()).containsExactly(storedInfo);

        assertThat(repository.getSqlExecutionSummary().totalSqlExecutions())
                .isEqualTo(storedInfo.statements().get(0).occurrenceCount());

        assertThat(repository.getSqlExecutionSummary().totalExecutionDurationNanos())
                .isEqualTo(storedInfo.durationNanos());
    }

    @Test
    @Timeout(value = 20)
    void shouldNeverExceedCapacityDuringConcurrentInsertions() throws Exception {
        int threadCount = 8;
        int entriesPerThread = 500;
        int capacity = 100;

        var repository = new InMemorySqlExecutionInfoRepository(capacity);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int thread = 0; thread < threadCount; thread++) {
                int threadId = thread;

                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();

                    for (int i = 0; i < entriesPerThread; i++) {
                        repository.save(createSimpleExecution(
                                "execution-" + threadId + "-" + i,
                                SqlCategory.UPDATE,
                                "UPDATE users SET name = ? WHERE id = ?",
                                100
                        ));
                    }

                    return null;
                }));
            }

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            for (Future<?> future : futures) {
                future.get(10, TimeUnit.SECONDS);
            }
        } finally {
            executor.shutdownNow();
        }

        assertThat(repository.count()).isEqualTo(capacity);
        assertThat(repository.findAll()).hasSize(capacity);

        var retainedEntries = repository.findAll();

        assertThat(retainedEntries)
                .extracting(SqlExecutionInfo::executionId)
                .doesNotHaveDuplicates();

        for (SqlExecutionInfo info : retainedEntries) {
            assertThat(repository.findById(info.executionId()))
                    .contains(info);
        }

        assertThat(repository.getSqlExecutionSummary().totalSqlExecutions())
                .isEqualTo((long) threadCount * entriesPerThread);
    }

    private static SqlExecutionInfo createSimpleExecution(
            String executionId,
            SqlCategory category,
            String sql,
            long durationNanos
    ) {
        return createSqlExecutionInfo(
                executionId,
                category,
                sql,
                1,
                SqlExecutionType.SIMPLE,
                durationNanos
        );
    }

    private static SqlExecutionInfo createBatchExecution(
            String executionId,
            long occurrenceCount,
            long durationNanos
    ) {
        return createSqlExecutionInfo(
                executionId,
                SqlCategory.UPDATE,
                "UPDATE users SET name = ? WHERE id = ?",
                occurrenceCount,
                SqlExecutionType.BATCH,
                durationNanos
        );
    }

    private static SqlExecutionInfo createSqlExecutionInfo(
            String executionId,
            SqlCategory category,
            String sql,
            long occurrenceCount,
            SqlExecutionType executionType,
            long durationNanos
    ) {
        return new SqlExecutionInfo(
                executionId,
                DATA_SOURCE_ID,
                List.of(new SqlStatementEntry(
                        sql,
                        occurrenceCount,
                        category
                )),
                executionType,
                EXECUTED_THREAD,
                EXECUTED_AT,
                durationNanos,
                SqlExecutionStatus.SUCCESS,
                null
        );
    }
}
