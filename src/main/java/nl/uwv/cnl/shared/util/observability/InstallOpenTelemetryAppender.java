package nl.uwv.cnl.shared.util.observability;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Appender;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.ILoggerFactory;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;

import java.util.Iterator;

@RequiredArgsConstructor
@Slf4j
public class InstallOpenTelemetryAppender implements InitializingBean {

    private final OpenTelemetry openTelemetry;

    @Override
    public void afterPropertiesSet() {
        OpenTelemetryAppender.install(this.openTelemetry);

        boolean found = false;
        ILoggerFactory factory = LoggerFactory.getILoggerFactory();
        if (factory instanceof LoggerContext loggerContext) {
            for (Logger logger : loggerContext.getLoggerList()) {
                Iterator<Appender<ILoggingEvent>> appenders = logger.iteratorForAppenders();
                while (appenders.hasNext()) {
                    Appender<ILoggingEvent> appender = appenders.next();
                    if (appender instanceof TruncatingOpenTelemetryAppender truncatingAppender) {
                        found = true;
                        log.info("OpenTelemetry installed into TruncatingOpenTelemetryAppender '{}' (maxMessageLength={}) on logger '{}'",
                                truncatingAppender.getName(), truncatingAppender.getMaxMessageLength(), logger.getName());
                    } else if (appender instanceof OpenTelemetryAppender) {
                        found = true;
                        log.info("OpenTelemetry installed into OpenTelemetryAppender '{}' on logger '{}'",
                                appender.getName(), logger.getName());
                    }
                }
            }
        }
        if (!found) {
            log.warn("OpenTelemetryAppender.install completed, but no OpenTelemetryAppender instance was found in the LoggerContext");
        }
    }
}
