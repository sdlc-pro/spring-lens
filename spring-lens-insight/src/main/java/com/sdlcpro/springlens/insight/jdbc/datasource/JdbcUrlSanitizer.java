package com.sdlcpro.springlens.insight.jdbc.datasource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.regex.Pattern;

final class JdbcUrlSanitizer {
    private static final Logger logger = LoggerFactory.getLogger(JdbcUrlSanitizer.class);

    private static final String MASK = "***";

    private static final String SENSITIVE_KEYS =
            "[\\w.\\-]*(?:password|passwd|pwd|passphrase|secret|token|apikey|api_key|accesskey|"
                    + "privatekey|credential|auth|username|user|uid)[\\w.\\-]*";

    private static final Pattern SENSITIVE_PARAMETER_PATTERN = Pattern.compile(
            "(?i)([?&;,:\\s])(" + SENSITIVE_KEYS + ")(\\s*=\\s*)(\\{[^}]*}|[^&;,\\s]*)");

    private static final Pattern URL_USER_INFO_PATTERN = Pattern.compile(
            "(?i)(//)([^/?#]*)@(?=[^@/?#]*(?:[/?#;]|$))");

    private static final Pattern ORACLE_CREDENTIALS_PATTERN = Pattern.compile(
            "(?i)(jdbc:oracle:(?:thin|oci|oci8):)([^/@]*)/(.*)@(?=[^@]*$|//|\\(|[\\w.\\-]+[:/]?)");

    private JdbcUrlSanitizer() {
        throw new UnsupportedOperationException("JdbcUrlSanitizer is a utility class and cannot be instantiated");
    }

    static String sanitize(String jdbcUrl) {
        if (jdbcUrl == null || jdbcUrl.isBlank()) {
            return jdbcUrl;
        }

        try {
            String sanitized = jdbcUrl;
            sanitized = ORACLE_CREDENTIALS_PATTERN.matcher(sanitized).replaceAll("$1" + MASK + "/" + MASK + "@");
            sanitized = URL_USER_INFO_PATTERN.matcher(sanitized).replaceAll("$1" + MASK + "@");
            sanitized = SENSITIVE_PARAMETER_PATTERN.matcher(sanitized).replaceAll("$1$2$3" + MASK);
            return sanitized;
        } catch (Exception ex) {
            logger.debug("Failed to sanitize the JDBC URL Ex: {}", ex.getMessage());
        }

        return "jdbc:".concat(MASK);
    }
}
