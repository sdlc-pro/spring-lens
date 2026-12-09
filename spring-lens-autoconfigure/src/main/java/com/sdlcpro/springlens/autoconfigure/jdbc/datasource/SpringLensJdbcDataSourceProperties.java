package com.sdlcpro.springlens.autoconfigure.jdbc.datasource;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import org.springframework.boot.context.properties.ConfigurationProperties;

@SpringLensInternalComponent
@ConfigurationProperties(prefix = "spring.lens.jdbc.datasource")
public class SpringLensJdbcDataSourceProperties {
    private boolean enabled = true;
    private final ConnectionPoolSnapshot connectionPoolSnapshot = new ConnectionPoolSnapshot();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public ConnectionPoolSnapshot getConnectionPoolSnapshot() {
        return connectionPoolSnapshot;
    }

    public static class ConnectionPoolSnapshot {
        private static final int MIN_MAX_ENTRIES = 10;
        private static final int MAX_MAX_ENTRIES = 1000;

        private int maxEntries = 500;

        public int getMaxEntries() {
            return maxEntries;
        }

        public void setMaxEntries(int maxEntries) {
            if (maxEntries < MIN_MAX_ENTRIES || maxEntries > MAX_MAX_ENTRIES) {
                throw new IllegalArgumentException(
                        "The value of ConnectionPoolSnapshot.maxEntries must be between %d and %d"
                                .formatted(MIN_MAX_ENTRIES, MAX_MAX_ENTRIES));
            }

            this.maxEntries = maxEntries;
        }
    }
}
