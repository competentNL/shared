package nl.uwv.cnl.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for HTTP request header size logging.
 */
@ConfigurationProperties(prefix = "cnl.log.request")
public class CnlRequestLoggingProperties {

    /**
     * Enable logging of total HTTP request header sizes for incoming servlet requests.
     */
    private boolean enabled = false;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
