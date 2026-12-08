package com.sdlcpro.springlens.insight.jdbc.interception;

import com.sdlcpro.springlens.model.jdbc.sql.SqlCategory;
import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionType;
import com.sdlcpro.springlens.model.jdbc.sql.SqlStatementEntry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Connection;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class SqlExecutionContextTest {

    @Mock
    private Connection mockConnection;


    @Test
    @DisplayName("Should initialize context correctly with default empty statement list and captured thread")
    void initialization_setsDefaultsCorrectly() {
        SqlExecutionContext context = new SqlExecutionContext("datasource-1", this.mockConnection, SqlExecutionType.SIMPLE);

        assertSame(mockConnection, context.getConnection());
        assertEquals(SqlExecutionType.SIMPLE, context.getExecutionType());
        assertNotNull(context.getExecutedThread());
        assertNotNull(context.getStatements());
        assertEquals(0, context.getStatements().size());
        assertNull(context.getExecutedAt());
        assertEquals(0L, context.getDurationNanos());
        assertNull(context.getError());
    }

    @Test
    @DisplayName("Should not initialized with null dataSourceId")
    void initialization_null_DataSourceId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new SqlExecutionContext(null, this.mockConnection, SqlExecutionType.SIMPLE),
                "The value of dataSourceId must not be blank"
        );
    }

    @Test
    @DisplayName("Should not initialized with null Connection")
    void initialization_null_Connection() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new SqlExecutionContext("datasource-1", null, SqlExecutionType.SIMPLE),
                "The connection instance must not be null"
        );
    }

    @Test
    @DisplayName("Should not initialized with null SqlExecutionType")
    void initialization_null_SqlExecutionType() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new SqlExecutionContext("datasource-1", this.mockConnection, null),
                "The value of executionType must not be null"
        );
    }

    @Test
    @DisplayName("Should correctly update and retrieve telemetry state via package-private setters")
    void stateTransitions_updateAndRetrieveSuccessfully() {
        SqlExecutionContext context = new SqlExecutionContext("datasource-1", this.mockConnection, SqlExecutionType.BATCH);

        Instant now = Instant.now();
        Throwable testError = new RuntimeException("DB Connection Timeout");
        List<SqlStatementEntry> entries = List.of(
                new SqlStatementEntry("SELECT * FROM users", 1200L, SqlCategory.SELECT)
        );
        context.setStatements(entries);
        context.setExecutedAt(now);
        context.setDurationNanos(1_500_000L);
        context.setError(testError);

        assertEquals(entries, context.getStatements());
        assertEquals(now, context.getExecutedAt());
        assertEquals(1_500_000L, context.getDurationNanos());
        assertSame(testError, context.getError());
    }

    @Test
    @DisplayName("Should handle null statement list gracefully by falling back to an empty list")
    void setStatements_nullInput_fallsBackToEmptyList() {
        SqlExecutionContext context = new SqlExecutionContext("datasource-1", this.mockConnection, SqlExecutionType.SIMPLE);
        context.setStatements(null);

        assertNotNull(context.getStatements());
        assertEquals(0, context.getStatements().size());
    }
}
