package nl.uwv.cnl.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for CompetentNL OpenTelemetry observability features.
 */
@ConfigurationProperties(prefix = "cnl.observability")
public class CnlObservabilityProperties {

    /**
     * Wrap DataSource beans with OpenTelemetry JDBC instrumentation when the {@code observability} profile is active.
     */
    private boolean datasourceWrappingEnabled = true;

    /**
     * Install the Spring-managed OpenTelemetry instance into Logback OpenTelemetry appenders
     * when the {@code observability} profile is active.
     */
    private boolean logbackAppenderInstallEnabled = true;

    /**
     * Enable the OpenTelemetry method tracing aspect when both {@code observability} and {@code performance} profiles are active.
     */
    private boolean tracingAspectEnabled = true;

    public boolean isDatasourceWrappingEnabled() {
        return datasourceWrappingEnabled;
    }

    public void setDatasourceWrappingEnabled(boolean datasourceWrappingEnabled) {
        this.datasourceWrappingEnabled = datasourceWrappingEnabled;
    }

    public boolean isLogbackAppenderInstallEnabled() {
        return logbackAppenderInstallEnabled;
    }

    public void setLogbackAppenderInstallEnabled(boolean logbackAppenderInstallEnabled) {
        this.logbackAppenderInstallEnabled = logbackAppenderInstallEnabled;
    }

    public boolean isTracingAspectEnabled() {
        return tracingAspectEnabled;
    }

    public void setTracingAspectEnabled(boolean tracingAspectEnabled) {
        this.tracingAspectEnabled = tracingAspectEnabled;
    }
}
