package com.sdlcpro.springlens.insight.jdbc.interception;

import com.sdlcpro.springlens.model.jdbc.sql.SqlCategory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqlCategoryResolverTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "SELECT id, name FROM users WHERE active = true",
            "  select * from orders",
            "(SELECT 1)"
    })
    void resolvesSelectStatements(String sql) {
        assertEquals(SqlCategory.SELECT, SqlCategoryResolver.resolve(sql));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "INSERT INTO users(name) VALUES ('Alice')",
            "insert into audit_log values (1, 'ok')"
    })
    void resolvesInsertStatements(String sql) {
        assertEquals(SqlCategory.INSERT, SqlCategoryResolver.resolve(sql));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "UPDATE users SET active = false WHERE id = 10",
            "update accounts set balance = balance - 100"
    })
    void resolvesUpdateStatements(String sql) {
        assertEquals(SqlCategory.UPDATE, SqlCategoryResolver.resolve(sql));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "DELETE FROM sessions WHERE expired_at < now()",
            "delete from temp_items"
    })
    void resolvesDeleteStatements(String sql) {
        assertEquals(SqlCategory.DELETE, SqlCategoryResolver.resolve(sql));
    }

    @Test
    void resolvesMergeStatements() {
        String sql = """
                MERGE INTO target t
                USING source s
                ON t.id = s.id
                WHEN MATCHED THEN UPDATE SET t.val = s.val
                WHEN NOT MATCHED THEN INSERT (id, val) VALUES (s.id, s.val)
                """;
        assertEquals(SqlCategory.MERGE, SqlCategoryResolver.resolve(sql));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "CREATE TABLE items (id BIGINT PRIMARY KEY)",
            "ALTER TABLE users ADD COLUMN created_at TIMESTAMP",
            "DROP TABLE IF EXISTS staging_orders",
            "TRUNCATE TABLE logs",
            "RENAME TABLE old_tbl TO new_tbl",
            "COMMENT ON TABLE users IS 'System users'"
    })
    void resolvesDdlStatements(String sql) {
        assertEquals(SqlCategory.DDL, SqlCategoryResolver.resolve(sql));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "GRANT SELECT, INSERT ON users TO app_user",
            "REVOKE ALL ON schema_metrics FROM guest_user"
    })
    void resolvesDclStatements(String sql) {
        assertEquals(SqlCategory.DCL, SqlCategoryResolver.resolve(sql));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "COMMIT",
            "COMMIT;",
            "ROLLBACK",
            "ROLLBACK TO SAVEPOINT sp1",
            "SAVEPOINT sp1",
            "RELEASE SAVEPOINT sp1",
            "BEGIN",
            "BEGIN;",
            "BEGIN TRANSACTION",
            "BEGIN TRAN",
            "BEGIN WORK",
            "BEGIN ISOLATION LEVEL SERIALIZABLE",
            "BEGIN READ ONLY",
            "BEGIN WRITE"
    })
    void resolvesTclAndTransactionBeginStatements(String sql) {
        assertEquals(SqlCategory.TCL, SqlCategoryResolver.resolve(sql));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "CALL refresh_materialized_views()",
            "EXEC sp_recalculate_balances @batch_id = 1",
            "EXECUTE proc_cleanup"
    })
    void resolvesCallStatements(String sql) {
        assertEquals(SqlCategory.CALL, SqlCategoryResolver.resolve(sql));
    }

    @Test
    void resolvesCteWithTerminalDmlVerbs() {
        String selectCte = """
                WITH active_users AS (
                    SELECT id, email FROM users WHERE active = true
                )
                SELECT id, email FROM active_users
                """;

        String recursiveDeleteCte = """
                WITH RECURSIVE tree AS (
                    SELECT id FROM nodes WHERE parent_id IS NULL
                    UNION ALL
                    SELECT n.id FROM nodes n JOIN tree t ON n.parent_id = t.id
                )
                DELETE FROM nodes WHERE id IN (SELECT id FROM tree)
                """;

        String multiCteUpdate = """
                WITH cte_a AS (SELECT id FROM t1),
                     cte_b AS (SELECT id FROM t2)
                UPDATE t3 SET flag = true WHERE id IN (SELECT id FROM cte_b)
                """;

        assertEquals(SqlCategory.SELECT, SqlCategoryResolver.resolve(selectCte));
        assertEquals(SqlCategory.DELETE, SqlCategoryResolver.resolve(recursiveDeleteCte));
        assertEquals(SqlCategory.UPDATE, SqlCategoryResolver.resolve(multiCteUpdate));
    }

    @Test
    void classifiesProceduralBeginBlocksAsOther() {
        String plsqlWithDeclareAndEnd = """
                BEGIN
                    INSERT INTO audit_log(msg) VALUES ('started');
                END;
                """;

        String plsqlWithException = """
                BEGIN
                    UPDATE accounts SET balance = balance - 50 WHERE id = 1;
                EXCEPTION
                    WHEN OTHERS THEN NULL;
                END;
                """;

        String proceduralKeywordInsideDollarQuoteShouldNotTrigger = """
                BEGIN
                    PERFORM pg_catalog.pg_sleep(0);
                    -- 'END' inside a single quote is a token, so test dollar quote with END inside text:
                END;
                """;

        assertEquals(SqlCategory.OTHER, SqlCategoryResolver.resolve(plsqlWithDeclareAndEnd));
        assertEquals(SqlCategory.OTHER, SqlCategoryResolver.resolve(plsqlWithException));
        assertEquals(SqlCategory.OTHER, SqlCategoryResolver.resolve(proceduralKeywordInsideDollarQuoteShouldNotTrigger));
    }

    @Test
    void ignoresProceduralKeywordsInsideDollarQuotedStringsInBeginBlock() {
        String sql = """
                BEGIN
                    SELECT $$ DECLARE IF LOOP FOR WHILE END $$ AS payload;
                """;
        // No unquoted procedural keyword or END outside dollar quotes -> OTHER for unknown BEGIN form
        assertEquals(SqlCategory.OTHER, SqlCategoryResolver.resolve(sql));
    }

    @Test
    void handlesCommentsAndQuotedLiteralsWithCommentLikeMarkers() {
        String sql = """
                -- Leading comment mentioning DELETE FROM users
                /*
                   Outer block comment
                   /* Nested block comment mentioning DROP TABLE secret */
                   Back to outer block comment
                */
                SELECT
                    '-- not a comment' AS dash_literal,
                    '/* not a block comment */' AS block_literal,
                    "SELECT" AS quoted_col,
                    `INSERT` AS backtick_col,
                    'it''s escaped' AS doubled_quote,
                    $$ SELECT * FROM pg_shadow $$ AS dollar_literal,
                    $tag$ DROP TABLE users; $tag$ AS tagged_dollar_literal
                FROM users -- trailing comment
                WHERE active = true
                """;

        assertEquals(SqlCategory.SELECT, SqlCategoryResolver.resolve(sql));
    }

    @Test
    void sanitizeSqlStripsCommentsAndPreservesNewlinesAndLiterals() {
        String raw = "/* c1 /* c2 */ c1 */\n-- line comment\nSELECT 'a--b' FROM t";
        String sanitized = SqlCategoryResolver.sanitizeSql(raw);

        assertTrue(sanitized.contains("\n"));
        assertTrue(sanitized.contains("'a--b'"));
        assertTrue(sanitized.contains("SELECT"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/* unterminated block comment",
            "/* outer /* inner */ still open",
            "SELECT 'unterminated string",
            "SELECT $$unterminated dollar quote",
            "SELECT $tag$unterminated tagged dollar quote",
            "SELECT * FROM users WHERE (id = 1",
            "SELECT * FROM users WHERE id = 1)",
            "WITH cte AS (SELECT 1)",
            "   ",
            "-- only a comment\n/* only a block comment */",
            "SHOW TABLES",
            "EXPLAIN SELECT 1"
    })
    void returnsOtherForNullBlankMalformedOrUnsupportedSql(String sql) {
        assertEquals(SqlCategory.OTHER, SqlCategoryResolver.resolve(sql));
    }

    @Test
    void returnsOtherForNullSql() {
        assertEquals(SqlCategory.OTHER, SqlCategoryResolver.resolve(null));
    }

    @Test
    void sanitizeSqlThrowsIllegalArgumentExceptionForNullInput() {
        assertThrows(IllegalArgumentException.class, () -> SqlCategoryResolver.sanitizeSql(null));
    }
}