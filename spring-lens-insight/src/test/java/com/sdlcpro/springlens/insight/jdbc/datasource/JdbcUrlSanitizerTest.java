package com.sdlcpro.springlens.insight.jdbc.datasource;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class JdbcUrlSanitizerTest {

    private static final String USER = "sdlc_pro_user_159";
    private static final String PASS = "S3cr3tP4ss0rd";
    private static final String MASK = "***";

    private static String assertNoLeak(String url, String... secrets) {
        String out = JdbcUrlSanitizer.sanitize(url);
        assertNotNull(out);
        for (String secret : secrets) {
            assertFalse(out.contains(secret),
                    () -> "Secret '" + secret + "' leaked.\n  input : " + url + "\n  output: " + out);
        }
        return out;
    }

    @Test
    void constructorIsPrivateAndThrows() throws Exception {
        Constructor<JdbcUrlSanitizer> ctor = JdbcUrlSanitizer.class.getDeclaredConstructor();
        ctor.setAccessible(true);
        InvocationTargetException ex = assertThrows(InvocationTargetException.class, ctor::newInstance);
        assertInstanceOf(UnsupportedOperationException.class, ex.getCause());
    }

    @Test
    void nullReturnsNull() {
        assertNull(JdbcUrlSanitizer.sanitize(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   ", "\t", "\n"})
    void blankInputReturnedAsIs(String blank) {
        assertEquals(blank, JdbcUrlSanitizer.sanitize(blank));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "jdbc:postgresql://localhost:5432/mydb",
            "jdbc:mysql://localhost:3306/mydb?useSSL=false&serverTimezone=UTC&autoReconnect=true",
            "jdbc:sqlserver://localhost:1433;databaseName=mydb;encrypt=true",
            "jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1",
            "jdbc:sqlite:/var/data/app.db",
            "jdbc:oracle:thin:@//dbhost:1521/ORCLPDB1",
            "jdbc:oracle:thin:@dbhost:1521:ORCL",
            "jdbc:postgresql://h1:5432,h2:5432/mydb?targetServerType=primary"
    })
    void urlsWithoutSecretsAreUnchanged(String url) {
        assertEquals(url, JdbcUrlSanitizer.sanitize(url));
    }

    @Test
    void userInfoIsMasked_exact() {
        assertEquals("jdbc:postgresql://" + MASK + "@host:5432/db",
                JdbcUrlSanitizer.sanitize("jdbc:postgresql://" + USER + ":" + PASS + "@host:5432/db"));
    }

    @Test
    void userInfoWithUsernameOnlyIsMasked() {
        String out = assertNoLeak("jdbc:postgresql://" + USER + "@host:5432/db", USER);
        assertTrue(out.contains("host:5432/db"), out);
    }

    @Test
    @DisplayName("CRITICAL: password containing '@' must not partially leak")
    void userInfoPasswordContainingAtSign() {
        String out = assertNoLeak("jdbc:postgresql://" + USER + ":p@ss@wordTail@host:5432/db",
                USER, "p@ss", "wordTail");
        assertTrue(out.endsWith("@host:5432/db"), out);
    }

    @Test
    void userInfoPasswordWithColonOrPercentEncoding() {
        assertNoLeak("jdbc:mysql://" + USER + ":ab:cd:" + PASS + "@host:3306/db", USER, PASS);
        assertNoLeak("jdbc:postgresql://" + USER + ":p%40ss%2Fw0rd@host/db", USER, "p%40ss", "w0rd");
    }

    @Test
    void userInfoWithMultiHostKeepsHosts() {
        String out = assertNoLeak("jdbc:postgresql://" + USER + ":" + PASS + "@h1:5432,h2:5432/db", USER, PASS);
        assertTrue(out.contains("h1:5432,h2:5432/db"), out);
    }

    @Test
    void mysqlUserAndPasswordParams_exact() {
        assertEquals("jdbc:mysql://host/db?user=" + MASK + "&password=" + MASK + "&useSSL=true",
                JdbcUrlSanitizer.sanitize("jdbc:mysql://host/db?user=" + USER + "&password=" + PASS + "&useSSL=true"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"password", "passwd", "pwd", "PASSWORD", "PaSsWoRd"})
    void passwordKeysAreCaseInsensitive(String key) {
        String out = assertNoLeak("jdbc:mysql://host/db?" + key + "=" + PASS, PASS);
        assertTrue(out.contains(key + "=" + MASK), out);
    }

    @ParameterizedTest
    @ValueSource(strings = {"user", "username", "uid", "USER", "UserName"})
    void userKeysAreMasked(String key) {
        assertNoLeak("jdbc:mysql://host/db?" + key + "=" + USER, USER);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "secret", "clientSecret", "secretKey", "token", "access_token", "accessToken",
            "authToken", "sessionToken", "apikey", "api_key", "accessKey", "privateKey", "passphrase"
    })
    @DisplayName("CRITICAL: secret/token-like keys (including prefix/suffix variants) are masked")
    void secretAndTokenKeysAreMasked(String key) {
        assertNoLeak("jdbc:vendor://host/db?" + key + "=" + PASS, PASS);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "sslpassword", "trustStorePassword", "keyStorePassword",
            "trustCertificateKeyStorePassword", "private_key_file_pwd", "oracle.net.wallet_password"
    })
    @DisplayName("CRITICAL: keystore/truststore/wallet passwords are masked")
    void storePasswordKeysAreMasked(String key) {
        assertNoLeak("jdbc:vendor://host/db?" + key + "=" + PASS, PASS);
    }

    @Test
    void neighbouringParamsArePreservedAndEmptyValueIsHandled() {
        String out = assertNoLeak("jdbc:mysql://host/db?useSSL=true&password=" + PASS + "&connectTimeout=5000", PASS);
        assertTrue(out.contains("useSSL=true"), out);
        assertTrue(out.contains("connectTimeout=5000"), out);

        String empty = JdbcUrlSanitizer.sanitize("jdbc:mysql://host/db?user=" + USER + "&password=&useSSL=true");
        assertFalse(empty.contains(USER));
        assertTrue(empty.contains("useSSL=true"), empty);
    }

    @Test
    void sqlServerSemicolonProperties() {
        String out = assertNoLeak(
                "jdbc:sqlserver://h:1433;databaseName=d;user=" + USER + ";password=" + PASS + ";encrypt=true",
                USER, PASS);
        assertTrue(out.contains("databaseName=d"), out);
        assertTrue(out.contains("encrypt=true"), out);
    }

    @Test
    @DisplayName("CRITICAL: SQL Server brace-quoted password containing ';' is fully masked")
    void sqlServerBracedPasswordWithSemicolon() {
        String out = assertNoLeak(
                "jdbc:sqlserver://h:1433;databaseName=d;user=sa;password={ab;" + PASS + "};encrypt=true",
                "ab;", PASS);
        assertTrue(out.contains("encrypt=true"), out);
    }

    @Test
    @DisplayName("CRITICAL: DB2 ':key=value;' properties are masked")
    void db2ColonDelimitedProperties() {
        assertNoLeak("jdbc:db2://h:50000/db:user=" + USER + ";password=" + PASS + ";", USER, PASS);
    }

    @Test
    void oracleThinCredentials_exact() {
        assertEquals("jdbc:oracle:thin:" + MASK + "/" + MASK + "@//host:1521/svc",
                JdbcUrlSanitizer.sanitize("jdbc:oracle:thin:" + USER + "/" + PASS + "@//host:1521/svc"));
    }

    @Test
    @DisplayName("CRITICAL: Oracle password containing '@' must not partially leak")
    void oraclePasswordContainingAtSign() {
        String out = assertNoLeak("jdbc:oracle:thin:" + USER + "/ti@gerTail@//host:1521/svc",
                USER, "ti@ger", "gerTail");
        assertTrue(out.endsWith("@//host:1521/svc"), out);
    }

    @ParameterizedTest
    @ValueSource(strings = {"thin", "oci", "oci8", "THIN"})
    void oracleDriverVariantsAndSidFormat(String driver) {
        assertNoLeak("jdbc:oracle:" + driver + ":" + USER + "/" + PASS + "@host:1521:ORCL", USER, PASS);
    }

    @Test
    void h2UpperCaseProperties() {
        assertNoLeak("jdbc:h2:mem:;USER=" + USER + ";PASSWORD=" + PASS, USER, PASS);
    }

    @Test
    @DisplayName("CRITICAL: credentials in both user-info and parameters")
    void userInfoAndParametersTogether() {
        String out = assertNoLeak(
                "jdbc:mysql://" + USER + ":" + PASS + "@host:3306/db?user=" + USER + "&password=" + PASS + "&useSSL=true",
                USER, PASS);
        assertTrue(out.contains("host:3306/db"), out);
        assertTrue(out.contains("useSSL=true"), out);
    }

    @Test
    void sanitizingTwiceGivesSameResult() {
        String[] urls = {
                "jdbc:postgresql://" + USER + ":" + PASS + "@host/db?password=" + PASS,
                "jdbc:oracle:thin:" + USER + "/" + PASS + "@//host:1521/svc",
                "jdbc:sqlserver://h;user=" + USER + ";password={a;" + PASS + "}"
        };
        for (String url : urls) {
            String once = JdbcUrlSanitizer.sanitize(url);
            assertEquals(once, JdbcUrlSanitizer.sanitize(once), "Not idempotent for: " + url);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "not a jdbc url", "jdbc:", "jdbc:mysql:", "//@", "?password=", "@@@@",
            "jdbc:mysql://host/db?&&&;;;", "jdbc:mysql://host/db?password=$1\\ab"
    })
    void malformedOrOddInputDoesNotThrow(String input) {
        assertDoesNotThrow(() -> JdbcUrlSanitizer.sanitize(input));
    }

    @Test
    void largeInputDoesNotCauseCatastrophicBacktracking() {
        String big = "a".repeat(50_000);
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            JdbcUrlSanitizer.sanitize("jdbc:mysql://host/db?password=" + big);
            JdbcUrlSanitizer.sanitize("jdbc:oracle:thin:" + big + "/" + big + "@host");
            JdbcUrlSanitizer.sanitize("jdbc:postgresql://" + "@".repeat(10_000) + "host/db");
        });
    }
}
