package nl.uwv.cnl.shared.util.observability;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.LoggerContextVO;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import org.slf4j.Marker;
import org.slf4j.event.KeyValuePair;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public class TruncatingOpenTelemetryAppender extends OpenTelemetryAppender {

    static final String TRUNCATION_SUFFIX = "... [TRUNCATED]";

    private int maxMessageLength = 4096;

    public void setMaxMessageLength(int maxMessageLength) {
        if (maxMessageLength <= 0) {
            addWarn("Ignoring non-positive maxMessageLength=" + maxMessageLength + "; keeping " + this.maxMessageLength);
            return;
        }
        this.maxMessageLength = maxMessageLength;
        addInfo("Max message length configured to " + maxMessageLength);
    }

    public int getMaxMessageLength() {
        return maxMessageLength;
    }

    @Override
    public void start() {
        super.start();
        addInfo("TruncatingOpenTelemetryAppender started with maxMessageLength=" + maxMessageLength);
    }

    @Override
    protected void append(ILoggingEvent event) {
        super.append(maybeTruncate(event));
    }

    /**
     * Returns a truncated view of the event if the formatted message exceeds maxMessageLength,
     * otherwise returns the original event unchanged.
     */
    ILoggingEvent maybeTruncate(ILoggingEvent event) {
        if (event == null) {
            return null;
        }
        String msg = event.getFormattedMessage();
        if (msg != null && msg.length() > maxMessageLength) {
            String truncated = msg.substring(0, maxMessageLength) + TRUNCATION_SUFFIX;
            return new TruncatedEventView(event, truncated);
        }
        return event;
    }

    /**
     * Minimal wrapper providing the truncated formatted message while
     * delegating all other metadata (MDC, markers, trace context, etc.) to the original event.
     */
    static final class TruncatedEventView implements ILoggingEvent {
        private final ILoggingEvent original;
        private final String truncatedMessage;

        TruncatedEventView(ILoggingEvent original, String truncatedMessage) {
            this.original = original;
            this.truncatedMessage = truncatedMessage;
        }

        @Override
        public String getFormattedMessage() {
            return truncatedMessage;
        }

        @Override
        public String getMessage() {
            return truncatedMessage;
        }

        @Override
        public Object[] getArgumentArray() {
            return null; // Parameters are already merged into getFormattedMessage()
        }

        @Override
        public String getThreadName() {
            return original.getThreadName();
        }

        @Override
        public Level getLevel() {
            return original.getLevel();
        }

        @Override
        public String getLoggerName() {
            return original.getLoggerName();
        }

        @Override
        public LoggerContextVO getLoggerContextVO() {
            return original.getLoggerContextVO();
        }

        @Override
        public IThrowableProxy getThrowableProxy() {
            return original.getThrowableProxy();
        }

        @Override
        public StackTraceElement[] getCallerData() {
            return original.getCallerData();
        }

        @Override
        public boolean hasCallerData() {
            return original.hasCallerData();
        }

        @Override
        public List<Marker> getMarkerList() {
            return original.getMarkerList();
        }

        @Override
        public Map<String, String> getMDCPropertyMap() {
            return original.getMDCPropertyMap();
        }

        @Override
        public Map<String, String> getMdc() {
            return original.getMDCPropertyMap();
        }

        @Override
        public long getTimeStamp() {
            return original.getTimeStamp();
        }

        @Override
        public int getNanoseconds() {
            return original.getNanoseconds();
        }

        @Override
        public Instant getInstant() {
            return original.getInstant();
        }

        @Override
        public long getSequenceNumber() {
            return original.getSequenceNumber();
        }

        @Override
        public List<KeyValuePair> getKeyValuePairs() {
            return original.getKeyValuePairs();
        }

        @Override
        public void prepareForDeferredProcessing() {
            original.prepareForDeferredProcessing();
        }
    }
}
