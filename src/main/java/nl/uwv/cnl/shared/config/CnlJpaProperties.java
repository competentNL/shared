package nl.uwv.cnl.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for Hibernate entity-change transaction logging.
 */
@ConfigurationProperties(prefix = "cnl.jpa.entity-change-logging")
public class CnlJpaProperties {

    /**
     * Enable logging of entity insert/update/delete counts per JPA transaction.
     */
    private boolean enabled = true;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
