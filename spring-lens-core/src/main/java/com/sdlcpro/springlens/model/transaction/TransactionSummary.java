package com.sdlcpro.springlens.model.transaction;

import com.sdlcpro.springlens.annotation.SpringLensWritable;
import com.sdlcpro.springlens.util.DefensiveCopies;

import java.util.Map;

/**
 * Immutable summary of aggregated transaction metrics.
 *
 * <p>Provides transaction counts grouped by propagation behavior, isolation
 * level, and execution status, along with read-only and overall totals.
 *
 * <p>Distribution maps are defensively copied and exposed as immutable maps.
 * Null distribution maps are normalized to empty maps.
 *
 * @param propagationDistribution distribution of transactions grouped by {@link PropagationBehavior}
 * @param isolationDistribution distribution of transactions grouped by {@link IsolationLevel}
 * @param statusDistribution distribution of transactions grouped by {@link TransactionExecutionStatus}
 * @param totalReadOnlyCount total number of recorded read-only transactions
 * @param totalTransactions total number of recorded transactions
 */
@SpringLensWritable
public record TransactionSummary(
        Map<PropagationBehavior, Long> propagationDistribution,
        Map<IsolationLevel, Long> isolationDistribution,
        Map<TransactionExecutionStatus, Long> statusDistribution,
        long totalReadOnlyCount,
        long totalTransactions) {

    /**
     * Pre-instantiated empty summary with zero counts and empty distributions.
     */
    private static final TransactionSummary EMPTY = new TransactionSummary(
            Map.of(),
            Map.of(),
            Map.of(),
            0L,
            0L
    );

    /**
     * Compact constructor that defensively copies all distribution maps
     * and ensures they are immutable and non-null.
     *
     * @param propagationDistribution distribution of transactions by propagation behavior
     * @param isolationDistribution distribution of transactions by isolation level
     * @param statusDistribution distribution of transactions by execution status
     * @param totalReadOnlyCount total number of recorded read-only transactions
     * @param totalTransactions total number of recorded transactions
     */
    public TransactionSummary {
        propagationDistribution =
                DefensiveCopies.immutableEnumMapOrEmpty(propagationDistribution);

        isolationDistribution =
                DefensiveCopies.immutableEnumMapOrEmpty(isolationDistribution);

        statusDistribution =
                DefensiveCopies.immutableEnumMapOrEmpty(statusDistribution);
    }

    /**
     * Returns the shared empty transaction summary.
     *
     * <p>The returned instance represents zero recorded transactions,
     * with empty distribution maps and zero counts.
     *
     * @return the shared empty summary instance
     */
    public static TransactionSummary empty() {
        return EMPTY;
    }
}
