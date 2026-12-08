package nl.uwv.cnl.shared.util;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.bootstrap.DefaultBootstrapContext;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GitInfoLoggerTest {

    @Test
    void logsGitMetadataWhenResourceExists() {
        Logger logger = (Logger) LoggerFactory.getLogger(GitInfoLogger.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            String props = """
                    git.branch=main
                    git.commit.id.abbrev=abc1234
                    git.commit.time=2026-12-08T12:00:00Z
                    git.commit.message.short=Initial release
                    """;
            GitInfoLogger listener = new GitInfoLogger(new ByteArrayResource(props.getBytes(StandardCharsets.UTF_8)));

            listener.onApplicationEvent(eventWithEnv(new StandardEnvironment()));

            assertThat(appender.list)
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .contains(
                            "Git Branch: main",
                            "Git Commit ID: abc1234",
                            "Git Commit Time: 2026-12-08T12:00:00Z",
                            "Git Commit message: Initial release"
                    );
        } finally {
            logger.detachAppender(appender);
        }
    }

    @Test
    void handlesMissingGitPropertiesGracefullyWithoutStackTrace() {
        Logger logger = (Logger) LoggerFactory.getLogger(GitInfoLogger.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            GitInfoLogger listener = new GitInfoLogger(new ClassPathResource("does-not-exist-git.properties"));

            listener.onApplicationEvent(eventWithEnv(new StandardEnvironment()));

            assertThat(appender.list)
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .anyMatch(msg -> msg.contains("No git.properties found on classpath"));
            assertThat(appender.list)
                    .allSatisfy(event -> assertThat(event.getThrowableProxy()).isNull());
        } finally {
            logger.detachAppender(appender);
        }
    }

    @Test
    void skipsLoggingWhenDisabledByProperty() {
        Logger logger = (Logger) LoggerFactory.getLogger(GitInfoLogger.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            StandardEnvironment env = new StandardEnvironment();
            env.getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                    GitInfoLogger.ENABLED_PROPERTY, "false"
            )));
            GitInfoLogger listener = new GitInfoLogger(new ClassPathResource("does-not-exist-git.properties"));

            listener.onApplicationEvent(eventWithEnv(env));

            assertThat(appender.list).isEmpty();
        } finally {
            logger.detachAppender(appender);
        }
    }

    private ApplicationEnvironmentPreparedEvent eventWithEnv(StandardEnvironment env) {
        return new ApplicationEnvironmentPreparedEvent(
                new DefaultBootstrapContext(),
                new SpringApplication(),
                new String[0],
                env
        );
    }
}
