package nl.uwv.cnl.shared.config;

import nl.uwv.cnl.shared.util.transaction.EntityChangeCountingIntegrator;
import org.hibernate.jpa.boot.spi.IntegratorProvider;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class HibernateEventListenerConfiguration {

    @Bean
    HibernatePropertiesCustomizer entityChangeCountingCustomizer() {
        return hibernateProperties -> hibernateProperties.put(
                "hibernate.integrator_provider", (IntegratorProvider) () -> List.of(new EntityChangeCountingIntegrator())
        );
    }
}
