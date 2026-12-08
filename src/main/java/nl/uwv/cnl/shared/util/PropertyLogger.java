package nl.uwv.cnl.shared.util;

import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.context.event.ApplicationPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.*;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.StreamSupport;

/**
 * Log all application properties
 */
@Slf4j
public class PropertyLogger implements ApplicationListener<ApplicationPreparedEvent> {

    static final String ENABLED_PROPERTY = "cnl.startup.property-logger.enabled";

    private static final List<String> SENSITIVE_KEYWORDS = List.of(
            "password", "passwd", "pwd", "token", "authorization",
            "secret", "key", "credential", "passphrase", "private",
            "jwt", "bearer", "cert"
    );

    private final AtomicBoolean runOnce = new AtomicBoolean(false);

    @Override
    public void onApplicationEvent(@NonNull ApplicationPreparedEvent event) {
        if (event.getApplicationContext().getParent() != null) {
            return;
        }
        Environment env = event.getApplicationContext().getEnvironment();
        if (!Boolean.TRUE.equals(env.getProperty(ENABLED_PROPERTY, Boolean.class, true))) {
            return;
        }
        if (!runOnce.getAndSet(true)) {
            logEnvironmentDetails(env);
        }
    }

    private void logEnvironmentDetails(Environment env) {
        log.info("====== Environment and configuration ======");
        logActiveProfiles(env);
        if (env instanceof AbstractEnvironment abstractEnv) {
            logPropertySources(abstractEnv);
            logProperties(abstractEnv);
        }
        log.info("===========================================");
    }

    private void logActiveProfiles(Environment env) {
        log.info("Active profiles: {}", Arrays.toString(env.getActiveProfiles()));
    }

    private void logPropertySources(AbstractEnvironment env) {
        MutablePropertySources sources = env.getPropertySources();
        String[] sourceNames = sources.stream()
                .filter(EnumerablePropertySource.class::isInstance)
                .map(PropertySource::getName)
                .toArray(String[]::new);
        log.info("Property sources: {}", Arrays.toString(sourceNames));
    }

    private void logProperties(AbstractEnvironment env) {
        MutablePropertySources sources = env.getPropertySources();
        StreamSupport.stream(sources.spliterator(), false)
                .filter(EnumerablePropertySource.class::isInstance)
                .map(ps -> ((EnumerablePropertySource<?>) ps).getPropertyNames())
                .flatMap(Arrays::stream)
                .distinct()
                .sorted()
                .forEach(prop -> logProperty(env, prop));
    }

    private void logProperty(Environment env, String prop) {
        try {
            String value = isSensitiveProperty(prop) ? "*****" : env.getProperty(prop);
            log.info("{}={}", prop, value);
        } catch (Exception e) {
            log.warn("{} -> {}", prop, e.getMessage());
        }
    }

    static boolean isSensitiveProperty(String propertyName) {
        String lower = propertyName.toLowerCase(Locale.ROOT);
        return SENSITIVE_KEYWORDS.stream().anyMatch(lower::contains);
    }
}