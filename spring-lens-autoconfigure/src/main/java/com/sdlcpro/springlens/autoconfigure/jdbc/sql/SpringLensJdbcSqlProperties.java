package com.sdlcpro.springlens.autoconfigure.jdbc.sql;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import org.springframework.boot.context.properties.ConfigurationProperties;

@SpringLensInternalComponent
@ConfigurationProperties(prefix = "spring.lens.jdbc.sql")
public class SpringLensJdbcSqlProperties {
    private static final int MIN_MAX_ENTRIES = 1;
    private static final int MAX_MAX_ENTRIES = 1_00_000;

    private boolean enabled = true;
    private int maxEntries = 2500;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getMaxEntries() {
        return maxEntries;
    }

    public void setMaxEntries(int maxEntries) {
        if (maxEntries < MIN_MAX_ENTRIES || maxEntries > MAX_MAX_ENTRIES) {
            throw new IllegalArgumentException(
                    "The value of maxEntries must be between %d and %d".formatted(MIN_MAX_ENTRIES, MAX_MAX_ENTRIES));
        }

        this.maxEntries = maxEntries;
    }
}
