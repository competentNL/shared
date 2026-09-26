package nl.uwv.cnl.shared.util.observability;

import io.opentelemetry.api.OpenTelemetry;

import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nl.uwv.cnl.shared.util.Profiles;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile(Profiles.OBSERVABILITY)
@RequiredArgsConstructor
@Slf4j
@Lazy(false)
class InstallOpenTelemetryAppender implements InitializingBean {

    private final OpenTelemetry openTelemetry;

    @Override
    public void afterPropertiesSet() {
        OpenTelemetryAppender.install(this.openTelemetry);
        log.info("OpenTelemetryAppender installed");
    }
}
