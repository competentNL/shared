package nl.uwv.cnl.shared.util;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationPreparedEvent;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PropertyLoggerTest {

    @Test
    void logsPropertiesAndMasksSensitiveValues() {
        Logger logger = (Logger) LoggerFactory.getLogger(PropertyLogger.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try (GenericApplicationContext context = new GenericApplicationContext()) {
            ConfigurableEnvironment env = context.getEnvironment();
            env.getPropertySources().addFirst(new MapPropertySource("testProps", Map.of(
                    "app.name", "competentnl-api",
                    "db.password", "s3cr3t",
                    "service.api.key", "my-key",
                    "oauth.client.secret", "top-secret",
                    "auth.jwt.issuer", "secret-jwt"
            )));

            PropertyLogger listener = new PropertyLogger();
            listener.onApplicationEvent(new ApplicationPreparedEvent(new SpringApplication(), new String[0], context));

            assertThat(appender.list)
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .contains(
                            "app.name=competentnl-api",
                            "db.password=*****",
                            "service.api.key=*****",
                            "oauth.client.secret=*****",
                            "auth.jwt.issuer=*****"
                    );
        } finally {
            logger.detachAppender(appender);
        }
    }

    @Test
    void skipsLoggingWhenDisabledByProperty() {
        Logger logger = (Logger) LoggerFactory.getLogger(PropertyLogger.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try (GenericApplicationContext context = new GenericApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("testProps", Map.of(
                    PropertyLogger.ENABLED_PROPERTY, "false",
                    "app.name", "should-not-log"
            )));

            new PropertyLogger().onApplicationEvent(
                    new ApplicationPreparedEvent(new SpringApplication(), new String[0], context));

            assertThat(appender.list).isEmpty();
        } finally {
            logger.detachAppender(appender);
        }
    }

    @Test
    void skipsChildContextsAndAllowsIndependentInstancesAcrossContexts() {
        Logger logger = (Logger) LoggerFactory.getLogger(PropertyLogger.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try (GenericApplicationContext parent = new GenericApplicationContext();
             GenericApplicationContext child = new GenericApplicationContext(parent)) {

            PropertyLogger childListener = new PropertyLogger();
            childListener.onApplicationEvent(new ApplicationPreparedEvent(new SpringApplication(), new String[0], child));
            assertThat(appender.list).isEmpty();

            new PropertyLogger().onApplicationEvent(new ApplicationPreparedEvent(new SpringApplication(), new String[0], parent));
            int firstCount = appender.list.size();
            assertThat(firstCount).isGreaterThan(0);

            new PropertyLogger().onApplicationEvent(new ApplicationPreparedEvent(new SpringApplication(), new String[0], parent));
            assertThat(appender.list.size()).isGreaterThan(firstCount);
        } finally {
            logger.detachAppender(appender);
        }
    }
}
