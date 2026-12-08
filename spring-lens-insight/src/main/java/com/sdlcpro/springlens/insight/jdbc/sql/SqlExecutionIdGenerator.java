package com.sdlcpro.springlens.insight.jdbc.sql;

import com.sdlcpro.springlens.util.RandomIdGenerator;

/**
 * Strategy for generating identifiers for intercepted SQL executions.
 */
public interface SqlExecutionIdGenerator {

    /**
     * Returns the shared default generator for SQL execution identifiers.
     *
     * @return the random id generator
     */
    static SqlExecutionIdGenerator getDefaultInstance() {
        return () -> RandomIdGenerator.generate(RandomIdGenerator.Length._16);
    }

    /**
     * Generates an identifier for a SQL execution.
     *
     * @return a non-null SQL execution identifier
     */
    String generate();
}
