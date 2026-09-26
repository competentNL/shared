package nl.uwv.cnl.shared.config;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import net.bull.javamelody.MonitoringFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URL;

/**
 * Send APM monitoring for performance analysis
 */
@Component
@Slf4j
@ConditionalOnProperty(name = "cnl.apm.enabled", havingValue = "true")
public class ApmConfig {

    @Value("${cnl.apm.server:}")
    private String server;

    @Value("${cnl.apm.node:http://${spring.cloud.client.ip-address:}:${server.port:8080}}")
    private String node;

    @Value("${spring.application.name:}")
    private String applicationName;

    /**
     * Use event listener instead of PostContruct to support lazy loaded applications as well
     */
    @EventListener
    public void postConstruct(ApplicationReadyEvent ignoredEvent) {
        try {
            final URL collectServerUrl = URI.create(server).toURL();
            final URL applicationNodeUrl = URI.create(node).toURL();

            log.info("Connect ({}) to APM ({})", applicationNodeUrl, collectServerUrl);
            MonitoringFilter.registerApplicationNodeInCollectServer(
                    applicationName, collectServerUrl, applicationNodeUrl);
        } catch (Throwable e) {
            log.warn("Exception", e);
        }
    }

    @PreDestroy
    public void preDestruct() {
        try {
            MonitoringFilter.unregisterApplicationNodeInCollectServer();
        } catch (Throwable e) {
            log.warn("Exception", e);
        }
    }
}