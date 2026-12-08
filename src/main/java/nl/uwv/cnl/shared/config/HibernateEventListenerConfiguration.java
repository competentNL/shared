package nl.uwv.cnl.shared.config;

import nl.uwv.cnl.shared.util.transaction.EntityChangeCountingIntegrator;
import org.hibernate.integrator.spi.Integrator;
import org.hibernate.jpa.boot.spi.IntegratorProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;

import java.util.ArrayList;
import java.util.List;

@AutoConfiguration
@ConditionalOnClass({IntegratorProvider.class, HibernatePropertiesCustomizer.class})
@ConditionalOnProperty(prefix = "cnl.jpa.entity-change-logging", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(CnlJpaProperties.class)
public class HibernateEventListenerConfiguration {

    @Bean
    @ConditionalOnMissingBean(name = "entityChangeCountingCustomizer")
    HibernatePropertiesCustomizer entityChangeCountingCustomizer() {
        return hibernateProperties -> {
            Object existing = hibernateProperties.get("hibernate.integrator_provider");
            if (existing instanceof IntegratorProvider existingProvider) {
                hibernateProperties.put("hibernate.integrator_provider", (IntegratorProvider) () -> {
                    List<Integrator> merged = new ArrayList<>(existingProvider.getIntegrators());
                    merged.add(new EntityChangeCountingIntegrator());
                    return merged;
                });
            } else {
                hibernateProperties.put(
                        "hibernate.integrator_provider",
                        (IntegratorProvider) () -> List.of(new EntityChangeCountingIntegrator())
                );
            }
        };
    }
}
