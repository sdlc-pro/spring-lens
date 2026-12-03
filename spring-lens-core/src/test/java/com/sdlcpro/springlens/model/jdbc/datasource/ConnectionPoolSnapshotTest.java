package com.sdlcpro.springlens.model.jdbc.datasource;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConnectionPoolSnapshotTest {

    @Test
    void shouldExposeSuppliedComponents() {
        Instant takenAt = Instant.parse("2026-12-03T09:00:00Z");

        ConnectionPoolSnapshot snapshot = new ConnectionPoolSnapshot(takenAt, 4, 6, 10, 2, 1, 0.4f);

        assertThat(snapshot.timestamp()).isEqualTo(takenAt);
        assertThat(snapshot.activeConnections()).isEqualTo(4);
        assertThat(snapshot.idleConnections()).isEqualTo(6);
        assertThat(snapshot.maximumPoolSize()).isEqualTo(10);
        assertThat(snapshot.minimumIdle()).isEqualTo(2);
        assertThat(snapshot.demandConnections()).isEqualTo(1);
        assertThat(snapshot.usage()).isEqualTo(0.4f);
    }

    @Test
    void shouldRejectNullTimestamp() {
        assertThatThrownBy(() -> new ConnectionPoolSnapshot(null, 4, 6, 10, 2, 1, 0.4f))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("timestamp must not be null");
    }
}
