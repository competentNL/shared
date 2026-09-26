package nl.uwv.cnl.shared.util;

import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;

import java.io.IOException;
import java.util.Properties;

/**
 * Log the git info as early as possible to make validation of the actual image being used possible.
 */
@Slf4j
public class GitInfoLogger implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    @Override
    public void onApplicationEvent(@NonNull ApplicationEnvironmentPreparedEvent event) {
        try {
            Properties gitProperties = PropertiesLoaderUtils.loadProperties(new ClassPathResource("git.properties"));

            log.info("Git Branch: {}", gitProperties.getProperty("git.branch"));
            log.info("Git Commit ID: {}", gitProperties.getProperty("git.commit.id.abbrev"));
            log.info("Git Commit Time: {}", gitProperties.getProperty("git.commit.time"));
            log.info("Git Commit message: {}", gitProperties.getProperty("git.commit.message.short"));
        } catch (IOException e) {
            log.warn("Unable to load git.properties", e);
        }
    }
}