package com.sdlcpro.springlens.insight.transaction;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TransactionInfoIdGeneratorTest {

    @Test
    void shouldReturnDefaultGenerator() {
        assertNotNull(TransactionInfoIdGenerator.getDefaultInstance());
    }

    @Test
    void shouldGenerateNonEmptyIdWithExpectedLength() {
        String id = TransactionInfoIdGenerator.getDefaultInstance().generate();

        assertNotNull(id);
        assertFalse(id.isEmpty());
        assertEquals(16, id.length());
    }

    @Test
    void shouldGenerateDistinctIds() {
        TransactionInfoIdGenerator generator = TransactionInfoIdGenerator.getDefaultInstance();
        int numberOfIds = 100;
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < numberOfIds; i++) {
            ids.add(generator.generate());
        }

        assertEquals(numberOfIds, ids.size());
    }

    @Test
    void shouldUseCustomGenerator() {
        TransactionInfoIdGenerator custom = () -> "fixed-id";

        assertEquals("fixed-id", custom.generate());
    }
}
