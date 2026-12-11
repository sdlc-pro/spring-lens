package com.sdlcpro.springlens.autoconfigure.transaction;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for Spring Lens transaction observability.
 *
 * <p>These properties are bound from the {@code spring.lens.transaction}
 * prefix and control how Spring Lens observes transaction execution.
 *
 * <p>Example:
 * <pre>{@code
 * spring.lens.transaction.enabled=true
 * }</pre>
 *
 * @since 2.0.0
 */
@SpringLensInternalComponent
@ConfigurationProperties(prefix = "spring.lens.transaction")
public class SpringLensTransactionProperties {

    /**
     * Whether transaction observability is enabled.
     * Defaults to {@code true}.
     */
    private boolean enabled = true;

    /**
     * Returns whether transaction observability is enabled.
     *
     * @return {@code true} if transaction observability is enabled,
     *         {@code false} otherwise
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Sets whether transaction observability is enabled.
     *
     * @param enabled {@code true} to enable transaction observability,
     *                {@code false} to disable it
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}