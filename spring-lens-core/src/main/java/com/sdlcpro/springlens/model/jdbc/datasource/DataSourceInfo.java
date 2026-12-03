package com.sdlcpro.springlens.model.jdbc.datasource;

import com.sdlcpro.springlens.util.Preconditions;

/**
 * Immutable metadata of a JDBC datasource inspected by Spring Lens.
 *
 * <p>Captures the identity of a datasource, the implementation class behind it,
 * the JDBC URL it connects to and the driver and database product information
 * reported by that driver.</p>
 *
 * <p>Validation rules:</p>
 * <ul>
 *     <li>dataSourceId must not be null or blank.</li>
 *     <li>implementedClass must not be null or blank.</li>
 *     <li>jdbcUrl must not be null or blank.</li>
 *     <li>username, driverName, driverVersion and databaseProductName are
 *     optional metadata and may be {@code null}.</li>
 * </ul>
 *
 * @param dataSourceId        identifier of the datasource, unique within the application
 * @param implementedClass    fully qualified name of the datasource implementation class
 * @param jdbcUrl             JDBC URL the datasource connects to
 * @param username            username used to open connections, when the driver exposes it
 * @param driverName          name of the JDBC driver, when the driver exposes it
 * @param driverVersion       version of the JDBC driver, when the driver exposes it
 * @param databaseProductName name of the database product, when the driver exposes it
 */
public record DataSourceInfo(

        String dataSourceId,

        String implementedClass,

        String jdbcUrl,

        String username,

        String driverName,

        String driverVersion,

        String databaseProductName

) {

    /**
     * Validates the required identity fields of the datasource.
     *
     * @throws IllegalArgumentException if dataSourceId, implementedClass or
     *                                  jdbcUrl is null or blank
     */
    public DataSourceInfo {
        Preconditions.hasText(
                dataSourceId,
                "The value of dataSourceId must not be blank"
        );

        Preconditions.hasText(
                implementedClass,
                "The value of implementedClass must not be blank"
        );

        Preconditions.hasText(
                jdbcUrl,
                "The value of jdbcUrl must not be blank"
        );
    }
}
