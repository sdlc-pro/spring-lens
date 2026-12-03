package com.sdlcpro.springlens.model.jdbc.datasource;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DataSourceInfoTest {

    @Test
    void shouldExposeSuppliedComponents() {
        DataSourceInfo info = new DataSourceInfo(
                "primary",
                "com.zaxxer.hikari.HikariDataSource",
                "jdbc:postgresql://localhost:5432/app",
                "app",
                "PostgreSQL JDBC Driver",
                "42.7.4",
                "PostgreSQL"
        );

        assertThat(info.dataSourceId()).isEqualTo("primary");
        assertThat(info.implementedClass()).isEqualTo("com.zaxxer.hikari.HikariDataSource");
        assertThat(info.jdbcUrl()).isEqualTo("jdbc:postgresql://localhost:5432/app");
        assertThat(info.username()).isEqualTo("app");
        assertThat(info.driverName()).isEqualTo("PostgreSQL JDBC Driver");
        assertThat(info.driverVersion()).isEqualTo("42.7.4");
        assertThat(info.databaseProductName()).isEqualTo("PostgreSQL");
    }

    @Test
    void shouldAllowMissingOptionalMetadata() {
        DataSourceInfo info = new DataSourceInfo(
                "primary",
                "com.zaxxer.hikari.HikariDataSource",
                "jdbc:postgresql://localhost:5432/app",
                null,
                null,
                null,
                null
        );

        assertThat(info.username()).isNull();
        assertThat(info.driverName()).isNull();
        assertThat(info.driverVersion()).isNull();
        assertThat(info.databaseProductName()).isNull();
    }

    @Test
    void shouldRejectNullDataSourceId() {
        assertThatThrownBy(() -> new DataSourceInfo(
                null,
                "com.zaxxer.hikari.HikariDataSource",
                "jdbc:postgresql://localhost:5432/app",
                null,
                null,
                null,
                null
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The value of dataSourceId must not be blank");
    }

    @Test
    void shouldRejectBlankImplementedClass() {
        assertThatThrownBy(() -> new DataSourceInfo(
                "primary",
                "  ",
                "jdbc:postgresql://localhost:5432/app",
                null,
                null,
                null,
                null
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The value of implementedClass must not be blank");
    }

    @Test
    void shouldRejectBlankJdbcUrl() {
        assertThatThrownBy(() -> new DataSourceInfo(
                "primary",
                "com.zaxxer.hikari.HikariDataSource",
                "",
                null,
                null,
                null,
                null
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The value of jdbcUrl must not be blank");
    }
}
