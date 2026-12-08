package nl.uwv.cnl.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for CompetentNL startup event listeners.
 */
@ConfigurationProperties(prefix = "cnl.startup")
public class CnlStartupProperties {

    private final GitInfo gitInfo = new GitInfo();
    private final PropertyLogger propertyLogger = new PropertyLogger();

    public GitInfo getGitInfo() {
        return gitInfo;
    }

    public PropertyLogger getPropertyLogger() {
        return propertyLogger;
    }

    public static class GitInfo {

        /**
         * Log git build metadata from {@code git.properties} during application startup.
         */
        private boolean enabled = true;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    public static class PropertyLogger {

        /**
         * Log active profiles, property sources, and masked environment properties during application startup.
         */
        private boolean enabled = true;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}
