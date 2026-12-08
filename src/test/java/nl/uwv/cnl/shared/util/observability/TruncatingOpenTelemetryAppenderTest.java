package nl.uwv.cnl.shared.util.observability;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.LoggingEvent;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TruncatingOpenTelemetryAppenderTest {

    @Test
    void leavesShortMessageUnchanged() {
        TruncatingOpenTelemetryAppender appender = new TruncatingOpenTelemetryAppender();
        appender.setMaxMessageLength(20);

        ILoggingEvent event = createEvent("short message");
        ILoggingEvent result = appender.maybeTruncate(event);

        assertThat(result).isSameAs(event);
    }

    @Test
    void truncatesLongMessageAndPreservesMetadata() {
        TruncatingOpenTelemetryAppender appender = new TruncatingOpenTelemetryAppender();
        appender.setMaxMessageLength(10);

        LoggingEvent event = createEvent("0123456789ABCDEF");
        event.setMDCPropertyMap(Map.of("traceId", "abc123"));

        ILoggingEvent result = appender.maybeTruncate(event);

        assertThat(result).isNotSameAs(event);
        assertThat(result.getFormattedMessage()).isEqualTo("0123456789" + TruncatingOpenTelemetryAppender.TRUNCATION_SUFFIX);
        assertThat(result.getMessage()).isEqualTo(result.getFormattedMessage());
        assertThat(result.getArgumentArray()).isNull();
        assertThat(result.getLevel()).isEqualTo(Level.INFO);
        assertThat(result.getLoggerName()).isEqualTo(event.getLoggerName());
        assertThat(result.getMDCPropertyMap()).containsEntry("traceId", "abc123");
        assertThat(result.getTimeStamp()).isEqualTo(event.getTimeStamp());
    }

    @Test
    void handlesNullEvent() {
        TruncatingOpenTelemetryAppender appender = new TruncatingOpenTelemetryAppender();
        assertThat(appender.maybeTruncate(null)).isNull();
    }

    @Test
    void ignoresNonPositiveMaxMessageLength() {
        TruncatingOpenTelemetryAppender appender = new TruncatingOpenTelemetryAppender();
        appender.setContext(new LoggerContext());
        int defaultLimit = appender.getMaxMessageLength();

        appender.setMaxMessageLength(0);
        assertThat(appender.getMaxMessageLength()).isEqualTo(defaultLimit);

        appender.setMaxMessageLength(-5);
        assertThat(appender.getMaxMessageLength()).isEqualTo(defaultLimit);
    }

    private LoggingEvent createEvent(String message) {
        LoggerContext context = new LoggerContext();
        Logger logger = context.getLogger("test.logger");
        return new LoggingEvent("fqcn", logger, Level.INFO, message, null, null);
    }
}
