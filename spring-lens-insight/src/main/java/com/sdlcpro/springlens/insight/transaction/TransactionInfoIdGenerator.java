package com.sdlcpro.springlens.insight.transaction;

import com.sdlcpro.springlens.util.RandomIdGenerator;

/**
 * Strategy for generating identifiers for transactions.
 */
public interface TransactionInfoIdGenerator {

    /**
     * Returns the default generator for transaction identifiers.
     *
     * @return the random id generator
     */
    static TransactionInfoIdGenerator getDefaultInstance() {
        return () -> RandomIdGenerator.generate(RandomIdGenerator.Length._16);
    }

    /**
     * Generates an identifier for a transaction.
     *
     * @return a non-null transaction identifier
     */
    String generate();
}
