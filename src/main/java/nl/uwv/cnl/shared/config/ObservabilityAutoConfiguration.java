package nl.uwv.cnl.shared.config;

import ch.qos.logback.classic.LoggerContext;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import nl.uwv.cnl.shared.util.Profiles;
import nl.uwv.cnl.shared.util.observability.InstallOpenTelemetryAppender;
import nl.uwv.cnl.shared.util.observability.OpenTelemetryTracingAspect;
import org.aspectj.lang.ProceedingJoinPoint;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

/**
 * Auto-configuration for CompetentNL OpenTelemetry observability components.
 */
@AutoConfiguration(afterName = {
        "org.springframework.boot.opentelemetry.autoconfigure.OpenTelemetrySdkAutoConfiguration",
        "org.springframework.boot.opentelemetry.autoconfigure.logging.OpenTelemetryLoggingAutoConfiguration"
})
@EnableConfigurationProperties(CnlObservabilityProperties.class)
public class ObservabilityAutoConfiguration {

    @Configuration(proxyBeanMethods = false)
    @Profile(Profiles.OBSERVABILITY)
    @ConditionalOnClass({OpenTelemetry.class, OpenTelemetryAppender.class, LoggerContext.class})
    @ConditionalOnProperty(prefix = "cnl.observability", name = "logback-appender-install-enabled", havingValue = "true", matchIfMissing = true)
    static class LogbackAppenderConfiguration {

        @Bean
        @Lazy(false)
        @ConditionalOnBean(OpenTelemetry.class)
        @ConditionalOnMissingBean
        InstallOpenTelemetryAppender installOpenTelemetryAppender(OpenTelemetry openTelemetry) {
            return new InstallOpenTelemetryAppender(openTelemetry);
        }
    }

    @Configuration(proxyBeanMethods = false)
    @Profile(Profiles.OBSERVABILITY + " & " + Profiles.PERFORMANCE)
    @ConditionalOnClass({OpenTelemetry.class, ProceedingJoinPoint.class})
    @ConditionalOnProperty(prefix = "cnl.observability", name = "tracing-aspect-enabled", havingValue = "true", matchIfMissing = true)
    static class TracingAspectConfiguration {

        @Bean
        @Lazy(false)
        @ConditionalOnBean(OpenTelemetry.class)
        @ConditionalOnMissingBean
        OpenTelemetryTracingAspect openTelemetryTracingAspect(OpenTelemetry openTelemetry, Environment environment) {
            String applicationName = environment.getProperty("spring.application.name", "application");
            return new OpenTelemetryTracingAspect(openTelemetry, applicationName);
        }
    }
}
