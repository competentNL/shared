package nl.uwv.cnl.shared.util.observability;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.jdbc.datasource.JdbcTelemetry;
import lombok.extern.slf4j.Slf4j;
import nl.uwv.cnl.shared.config.CnlObservabilityProperties;
import nl.uwv.cnl.shared.util.Profiles;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

import javax.sql.DataSource;

@AutoConfiguration(afterName = "org.springframework.boot.opentelemetry.autoconfigure.OpenTelemetrySdkAutoConfiguration")
@Profile(Profiles.OBSERVABILITY)
@ConditionalOnClass({DataSource.class, JdbcTelemetry.class, OpenTelemetry.class})
@ConditionalOnProperty(prefix = "cnl.observability", name = "datasource-wrapping-enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(CnlObservabilityProperties.class)
@Slf4j
public class OpenTelemetryDataSourceWrapperConfig {

    @Bean
    @ConditionalOnMissingBean(name = "openTelemetryDataSourcePostProcessor")
    public static BeanPostProcessor openTelemetryDataSourcePostProcessor(ObjectProvider<OpenTelemetry> openTelemetryProvider) {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(@NonNull Object bean, @NonNull String beanName) throws BeansException {
                if (bean instanceof DataSource originalDataSource) {
                    // Prevent double-wrapping or infinite recursion loops
                    if (!originalDataSource.getClass().getName().contains("OpenTelemetryDataSource")) {
                        OpenTelemetry openTelemetry = openTelemetryProvider.getIfAvailable();
                        if (openTelemetry != null) {
                            log.info("Datasource '{}' wrapped with OpenTelemetry JDBC instrumentation", beanName);
                            return JdbcTelemetry.builder(openTelemetry)
                                    .build()
                                    .wrap(originalDataSource);
                        }
                    }
                }
                return bean;
            }
        };
    }
}
