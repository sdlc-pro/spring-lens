package com.sdlcpro.springlens.insight.jdbc.interception;

import com.sdlcpro.springlens.model.jdbc.sql.SqlCategory;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves SQL statements into their corresponding {@link SqlCategory}.
 *
 * <p>
 * Supports multi-line SQL, line and nested block comments, quoted
 * literals, escaped characters, PostgreSQL dollar-quoted strings,
 * leading parentheses, CTEs, nested subqueries, transaction statements,
 * and callable statements.
 * </p>
 *
 * <p>
 * This is a lightweight SQL classifier, not a complete SQL parser.
 * Malformed or unsupported SQL is classified as {@link SqlCategory#OTHER}.
 * </p>
 */
public final class SqlCategoryResolver {

    private static final Pattern TOKEN_PATTERN =
            Pattern.compile("[A-Za-z_][A-Za-z0-9_$]*");

    private static final Pattern DOLLAR_QUOTE_PATTERN =
            Pattern.compile("\\$(?:[A-Za-z_][A-Za-z0-9_]*)?\\$");

    private static final Set<String> DDL_KEYWORDS = Set.of(
            "CREATE", "ALTER", "DROP", "TRUNCATE", "RENAME", "COMMENT"
    );

    private static final Set<String> DCL_KEYWORDS = Set.of(
            "GRANT", "REVOKE"
    );

    private static final Set<String> TCL_KEYWORDS = Set.of(
            "COMMIT", "ROLLBACK", "SAVEPOINT", "RELEASE"
    );

    private static final Set<String> CALL_KEYWORDS = Set.of(
            "CALL", "EXEC", "EXECUTE"
    );

    private static final Set<String> DML_KEYWORDS = Set.of(
            "SELECT", "INSERT", "UPDATE", "DELETE", "MERGE"
    );

    private static final Set<String> PROCEDURAL_KEYWORDS = Set.of(
            "DECLARE", "EXCEPTION", "CURSOR", "PRAGMA",
            "LOOP", "IF", "ELSIF", "RAISE", "ATOMIC",
            "WHILE", "FOR", "END"
    );

    private static final Set<String> BEGIN_TRANSACTION_QUALIFIERS = Set.of(
            "TRANSACTION", "TRAN", "WORK", "ISOLATION", "READ", "WRITE"
    );

    private SqlCategoryResolver() {
        throw new UnsupportedOperationException(
                "Utility class cannot be instantiated"
        );
    }

    /**
     * Resolves the category of the supplied SQL statement.
     *
     * @param sql raw SQL statement
     * @return resolved SQL category, or {@link SqlCategory#OTHER} for invalid input
     */
    public static SqlCategory resolve(String sql) {

        if (sql == null || sql.isBlank()) {
            return SqlCategory.OTHER;
        }

        try {
            String sanitized = sanitizeSql(sql);

            if (sanitized.isBlank()) {
                return SqlCategory.OTHER;
            }

            if (!hasBalancedParentheses(sanitized)) {
                return SqlCategory.OTHER;
            }

            return resolveSanitized(sanitized);

        } catch (IllegalArgumentException ex) {
            return SqlCategory.OTHER;
        } catch (RuntimeException ex) {
            // Never propagate parsing failures into JDBC interception.
            return SqlCategory.OTHER;
        }
    }

    /**
     * Removes SQL comments while preserving quoted values.
     *
     * <p>
     * Supports line comments, nested block comments, single-quoted
     * strings, double-quoted identifiers, backtick identifiers,
     * doubled quotes, backslash escapes, and PostgreSQL dollar-quoted
     * strings.
     * </p>
     *
     * <p>
     * Unterminated comments and quoted values cause an
     * {@link IllegalArgumentException}.
     * </p>
     *
     * @param sql raw SQL
     * @return sanitized SQL
     * @throws IllegalArgumentException if lexical constructs are incomplete
     */
    static String sanitizeSql(String sql) {

        if (sql == null) {
            throw new IllegalArgumentException("SQL cannot be null");
        }

        StringBuilder result = new StringBuilder(sql.length());

        int length = sql.length();
        int index = 0;
        int blockDepth = 0;

        char quoteChar = 0;
        String dollarDelimiter = null;

        while (index < length) {

            char current = sql.charAt(index);
            char next = index + 1 < length
                    ? sql.charAt(index + 1)
                    : 0;

            if (dollarDelimiter != null) {

                if (sql.startsWith(dollarDelimiter, index)) {

                    result.append(dollarDelimiter);
                    index += dollarDelimiter.length();
                    dollarDelimiter = null;

                } else {
                    result.append(current);
                    index++;
                }

                continue;
            }

            if (quoteChar != 0) {

                result.append(current);

                if (current == '\\' && index + 1 < length) {

                    result.append(next);
                    index += 2;
                    continue;
                }

                if (current == quoteChar) {

                    if (next == quoteChar) {

                        result.append(next);
                        index += 2;
                        continue;
                    }

                    quoteChar = 0;
                }

                index++;
                continue;
            }

            if (blockDepth > 0) {

                if (current == '/' && next == '*') {

                    blockDepth++;
                    result.append("  ");
                    index += 2;
                    continue;
                }

                if (current == '*' && next == '/') {

                    blockDepth--;
                    result.append("  ");
                    index += 2;
                    continue;
                }

                result.append(
                        current == '\n' || current == '\r'
                                ? current
                                : ' '
                );

                index++;
                continue;
            }

            if (current == '/' && next == '*') {

                blockDepth = 1;
                result.append("  ");
                index += 2;
                continue;
            }

            if (current == '-' && next == '-') {

                while (index < length) {

                    char commentChar = sql.charAt(index);

                    if (commentChar == '\n' || commentChar == '\r') {
                        break;
                    }

                    result.append(' ');
                    index++;
                }

                continue;
            }

            if (current == '$') {

                String delimiter = matchDollarDelimiter(sql, index);
                if (delimiter != null) {

                    dollarDelimiter = delimiter;
                    result.append(delimiter);
                    index += delimiter.length();
                    continue;
                }
            }

            if (current == '\''
                    || current == '"'
                    || current == '`') {

                quoteChar = current;
                result.append(current);
                index++;
                continue;
            }

            result.append(current);
            index++;
        }

        if (blockDepth != 0) {
            throw new IllegalArgumentException(
                    "Unterminated SQL block comment"
            );
        }

        if (quoteChar != 0) {
            throw new IllegalArgumentException(
                    "Unterminated SQL quoted value"
            );
        }

        if (dollarDelimiter != null) {
            throw new IllegalArgumentException(
                    "Unterminated dollar-quoted SQL value"
            );
        }

        return result.toString();
    }

    /**
     * Validates parentheses outside quoted and dollar-quoted values.
     *
     * @param sql sanitized SQL
     * @return {@code true} if parentheses are balanced
     */
    private static boolean hasBalancedParentheses(String sql) {

        int depth = 0;
        char quote = 0;
        String dollarDelimiter = null;

        int index = 0;

        while (index < sql.length()) {

            char current = sql.charAt(index);
            char next = index + 1 < sql.length()
                    ? sql.charAt(index + 1)
                    : 0;

            if (dollarDelimiter != null) {

                if (sql.startsWith(dollarDelimiter, index)) {
                    index += dollarDelimiter.length();
                    dollarDelimiter = null;
                } else {
                    index++;
                }

                continue;
            }

            if (quote != 0) {

                if (current == '\\' && index + 1 < sql.length()) {
                    index += 2;
                    continue;
                }

                if (current == quote) {

                    if (next == quote) {
                        index += 2;
                        continue;
                    }

                    quote = 0;
                }

                index++;
                continue;
            }

            if (current == '\'' || current == '"' || current == '`') {
                quote = current;
                index++;
                continue;
            }

            if (current == '$') {

                String delimiter = matchDollarDelimiter(sql, index);
                if (delimiter != null) {
                    dollarDelimiter = delimiter;
                    index += delimiter.length();
                    continue;
                }
            }

            if (current == '(') {
                depth++;
            } else if (current == ')') {

                depth--;

                if (depth < 0) {
                    return false;
                }
            }

            index++;
        }

        return depth == 0;
    }

    /**
     * Resolves sanitized SQL by its leading keyword.
     *
     * @param sql sanitized SQL
     * @return SQL category
     */
    private static SqlCategory resolveSanitized(String sql) {

        int start = stripLeadingPunctuationIndex(sql, 0);

        if (start >= sql.length()) {
            return SqlCategory.OTHER;
        }

        String keyword = extractKeyword(sql, start);

        if (keyword == null) {
            return SqlCategory.OTHER;
        }

        return switch (keyword) {

            case "SELECT" -> SqlCategory.SELECT;
            case "INSERT" -> SqlCategory.INSERT;
            case "UPDATE" -> SqlCategory.UPDATE;
            case "DELETE" -> SqlCategory.DELETE;
            case "MERGE" -> SqlCategory.MERGE;

            case "WITH" -> resolveCte(sql, start);

            case "BEGIN" -> resolveBeginStatement(sql, start);

            default -> mapNonDmlKeyword(keyword);
        };
    }

    /**
     * Traverses CTE definitions and finds the primary top-level DML verb.
     *
     * @param sql complete sanitized SQL
     * @param withPosition position of {@code WITH}
     * @return primary statement category
     */
    private static SqlCategory resolveCte(
            String sql,
            int withPosition) {

        int position = skipKeyword(sql, withPosition);

        position = skipOptionalKeyword(sql, position, "RECURSIVE");

        int depth = 0;
        boolean cteBodyClosed = false;

        char quote = 0;
        String dollarDelimiter = null;

        while (position < sql.length()) {

            char current = sql.charAt(position);
            char next = position + 1 < sql.length()
                    ? sql.charAt(position + 1)
                    : 0;

            if (dollarDelimiter != null) {

                if (sql.startsWith(dollarDelimiter, position)) {
                    position += dollarDelimiter.length();
                    dollarDelimiter = null;
                } else {
                    position++;
                }

                continue;
            }

            if (quote != 0) {

                if (current == '\\' && position + 1 < sql.length()) {
                    position += 2;
                    continue;
                }

                if (current == quote) {

                    if (next == quote) {
                        position += 2;
                        continue;
                    }

                    quote = 0;
                }

                position++;
                continue;
            }

            if (current == '\'' || current == '"' || current == '`') {
                quote = current;
                position++;
                continue;
            }

            if (current == '$') {

                String delimiter = matchDollarDelimiter(sql, position);
                if (delimiter != null) {
                    dollarDelimiter = delimiter;
                    position += delimiter.length();
                    continue;
                }
            }

            if (current == '(') {

                depth++;
                position++;
                continue;
            }

            if (current == ')') {

                if (depth == 0) {
                    return SqlCategory.OTHER;
                }

                depth--;

                if (depth == 0) {
                    cteBodyClosed = true;
                }

                position++;
                continue;
            }

            if (depth == 0 && cteBodyClosed) {

                if (current == ',') {

                    cteBodyClosed = false;
                    position++;
                    continue;
                }

                if (Character.isLetter(current) || current == '_') {

                    String token = readToken(sql, position);

                    if (DML_KEYWORDS.contains(token)) {
                        return mapDirectVerb(token);
                    }

                    position += token.length();
                    continue;
                }
            }

            position++;
        }

        return SqlCategory.OTHER;
    }

    /**
     * Distinguishes transaction {@code BEGIN} statements from procedural blocks.
     *
     * @param sql complete SQL
     * @param beginPosition position of {@code BEGIN}
     * @return {@link SqlCategory#TCL} or {@link SqlCategory#OTHER}
     */
    private static SqlCategory resolveBeginStatement(
            String sql,
            int beginPosition) {

        int position = skipKeyword(sql, beginPosition);

        position = skipWhitespace(sql, position);

        if (position >= sql.length()
                || sql.charAt(position) == ';') {

            return SqlCategory.TCL;
        }

        String firstToken = extractKeyword(sql, position);

        if (firstToken == null) {
            return SqlCategory.OTHER;
        }

        if (BEGIN_TRANSACTION_QUALIFIERS.contains(firstToken)) {
            return SqlCategory.TCL;
        }

        // Scan unquoted tokens lazily without allocating a list.
        int index = position;
        char quote = 0;
        String dollarDelimiter = null;

        while (index < sql.length()) {

            char current = sql.charAt(index);
            char next = index + 1 < sql.length()
                    ? sql.charAt(index + 1)
                    : 0;

            if (dollarDelimiter != null) {

                if (sql.startsWith(dollarDelimiter, index)) {
                    index += dollarDelimiter.length();
                    dollarDelimiter = null;
                } else {
                    index++;
                }

                continue;
            }

            if (quote != 0) {

                if (current == '\\' && index + 1 < sql.length()) {
                    index += 2;
                    continue;
                }

                if (current == quote) {

                    if (next == quote) {
                        index += 2;
                        continue;
                    }

                    quote = 0;
                }

                index++;
                continue;
            }

            if (current == '\'' || current == '"' || current == '`') {
                quote = current;
                index++;
                continue;
            }

            if (current == '$') {

                String delimiter = matchDollarDelimiter(sql, index);
                if (delimiter != null) {
                    dollarDelimiter = delimiter;
                    index += delimiter.length();
                    continue;
                }
            }

            if (Character.isLetter(current) || current == '_') {

                String token = readToken(sql, index);
                if (PROCEDURAL_KEYWORDS.contains(token)) {
                    return SqlCategory.OTHER;
                }
                index += token.length();
                continue;
            }

            index++;
        }

        return SqlCategory.OTHER;
    }

    /**
     * Matches a PostgreSQL dollar-quote delimiter (such as {@code $$} or {@code $tag$})
     * starting at {@code index}.
     *
     * @param sql SQL text
     * @param index starting index of {@code $}
     * @return matched delimiter, or {@code null} if none matches
     */
    private static String matchDollarDelimiter(String sql, int index) {

        if (index < 0 || index >= sql.length() || sql.charAt(index) != '$') {
            return null;
        }

        Matcher matcher = DOLLAR_QUOTE_PATTERN.matcher(sql);
        matcher.region(index, sql.length());
        matcher.useTransparentBounds(true);

        return matcher.lookingAt() ? matcher.group() : null;
    }

    /**
     * Maps non-DML SQL keywords.
     *
     * @param keyword uppercase keyword
     * @return corresponding category
     */
    private static SqlCategory mapNonDmlKeyword(String keyword) {

        if (DDL_KEYWORDS.contains(keyword)) {
            return SqlCategory.DDL;
        }

        if (DCL_KEYWORDS.contains(keyword)) {
            return SqlCategory.DCL;
        }

        if (TCL_KEYWORDS.contains(keyword)) {
            return SqlCategory.TCL;
        }

        if (CALL_KEYWORDS.contains(keyword)) {
            return SqlCategory.CALL;
        }

        return SqlCategory.OTHER;
    }

    /**
     * Maps a confirmed DML keyword.
     *
     * @param keyword uppercase DML keyword
     * @return corresponding category
     */
    private static SqlCategory mapDirectVerb(String keyword) {

        return switch (keyword) {

            case "SELECT" -> SqlCategory.SELECT;
            case "INSERT" -> SqlCategory.INSERT;
            case "UPDATE" -> SqlCategory.UPDATE;
            case "DELETE" -> SqlCategory.DELETE;
            case "MERGE" -> SqlCategory.MERGE;

            default -> SqlCategory.OTHER;
        };
    }

    /**
     * Extracts an uppercase SQL keyword at a specified position.
     *
     * @param sql SQL text
     * @param position starting position
     * @return uppercase keyword or null
     */
    private static String extractKeyword(String sql, int position) {

        if (position < 0 || position >= sql.length()) {
            return null;
        }

        Matcher matcher = TOKEN_PATTERN.matcher(sql);
        matcher.region(position, sql.length());
        matcher.useTransparentBounds(true);

        return matcher.lookingAt()
                ? matcher.group().toUpperCase(Locale.ROOT)
                : null;
    }

    /**
     * Reads a token from a specified position.
     *
     * @param sql SQL text
     * @param position starting position
     * @return uppercase token
     */
    private static String readToken(String sql, int position) {

        Matcher matcher = TOKEN_PATTERN.matcher(sql);
        matcher.region(position, sql.length());
        matcher.useTransparentBounds(true);

        if (!matcher.lookingAt()) {
            return "";
        }

        return matcher.group().toUpperCase(Locale.ROOT);
    }

    /**
     * Skips a keyword and returns the next position.
     *
     * @param sql SQL text
     * @param position keyword position
     * @return position after keyword
     */
    private static int skipKeyword(String sql, int position) {

        String keyword = extractKeyword(sql, position);

        return keyword == null
                ? position
                : position + keyword.length();
    }

    /**
     * Skips an optional keyword.
     *
     * @param sql SQL text
     * @param position current position
     * @param keyword expected optional keyword
     * @return updated position
     */
    private static int skipOptionalKeyword(
            String sql,
            int position,
            String keyword) {

        int index = skipWhitespace(sql, position);

        String candidate = extractKeyword(sql, index);

        if (keyword.equals(candidate)) {
            return index + candidate.length();
        }

        return position;
    }

    /**
     * Skips whitespace characters.
     *
     * @param sql SQL text
     * @param position starting position
     * @return next non-whitespace position
     */
    private static int skipWhitespace(String sql, int position) {

        int index = position;

        while (index < sql.length()
                && Character.isWhitespace(sql.charAt(index))) {

            index++;
        }

        return index;
    }

    /**
     * Finds the first meaningful character after leading punctuation.
     *
     * @param sql SQL text
     * @param start starting position
     * @return first meaningful character index
     */
    private static int stripLeadingPunctuationIndex(
            String sql,
            int start) {

        int index = start;

        while (index < sql.length()) {

            char current = sql.charAt(index);

            if (Character.isWhitespace(current)
                    || current == ';'
                    || current == '(') {

                index++;

            } else {
                break;
            }
        }

        return index;
    }
}