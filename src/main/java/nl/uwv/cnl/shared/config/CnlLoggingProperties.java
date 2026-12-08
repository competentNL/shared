package nl.uwv.cnl.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration properties for CompetentNL AOP method call logging.
 */
@ConfigurationProperties(prefix = "cnl.aop.logging")
public class CnlLoggingProperties {

    /**
     * Enable AOP method call logging.
     */
    private boolean enabled = false;

    /**
     * Log all public methods under {@code nl.uwv.cnl} (excluding {@code nl.uwv.cnl.shared})
     * instead of only methods/classes annotated with {@code @LogMethodCall}.
     */
    private boolean all = false;

    /**
     * Maximum character length of logged method return values.
     * {@code 0} omits return values; negative values disable truncation.
     */
    private int size = 0;

    /**
     * Optional list of class names, fully qualified names, or wildcard patterns (using {@code *})
     * to filter which {@code @LogMethodCall} targets are logged. Empty means all annotated targets.
     */
    private List<String> classes = new ArrayList<>();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isAll() {
        return all;
    }

    public void setAll(boolean all) {
        this.all = all;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public List<String> getClasses() {
        return classes;
    }

    public void setClasses(List<String> classes) {
        this.classes = classes != null ? classes : new ArrayList<>();
    }
}
