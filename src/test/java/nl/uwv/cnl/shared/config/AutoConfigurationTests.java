package nl.uwv.cnl.shared.config;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.jdbc.datasource.JdbcTelemetry;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import nl.uwv.cnl.shared.util.LoggingAspect;
import nl.uwv.cnl.shared.util.Profiles;
import nl.uwv.cnl.shared.util.RequestHeaderSizeLoggingFilter;
import nl.uwv.cnl.shared.util.observability.InstallOpenTelemetryAppender;
import nl.uwv.cnl.shared.util.observability.OpenTelemetryDataSourceWrapperConfig;
import nl.uwv.cnl.shared.util.observability.OpenTelemetryTracingAspect;
import nl.uwv.cnl.shared.util.transaction.EntityChangeCountingIntegrator;
import org.aspectj.lang.ProceedingJoinPoint;
import org.hibernate.integrator.spi.Integrator;
import org.hibernate.jpa.boot.spi.IntegratorProvider;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.opentelemetry.autoconfigure.OpenTelemetrySdkAutoConfiguration;
import org.springframework.boot.opentelemetry.autoconfigure.logging.OpenTelemetryLoggingAutoConfiguration;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.core.io.ClassPathResource;

import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class AutoConfigurationTests {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    HibernateEventListenerConfiguration.class,
                    LoggingAutoConfiguration.class,
                    ObservabilityAutoConfiguration.class,
                    OpenTelemetryDataSourceWrapperConfig.class
            ));

    private final WebApplicationContextRunner webContextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    HibernateEventListenerConfiguration.class,
                    LoggingAutoConfiguration.class,
                    ObservabilityAutoConfiguration.class,
                    OpenTelemetryDataSourceWrapperConfig.class
            ));

    @Test
    void allAutoConfigurationImportsExistAndAreLoadable() throws Exception {
        ClassPathResource importsResource = new ClassPathResource(
                "META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports");
        assertThat(importsResource.exists()).isTrue();

        List<String> classNames;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(importsResource.getInputStream(), StandardCharsets.UTF_8))) {
            classNames = reader.lines()
                    .map(String::trim)
                    .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                    .toList();
        }

        assertThat(classNames).isNotEmpty();
        for (String className : classNames) {
            Class<?> clazz = Class.forName(className);
            assertThat(clazz.isAnnotationPresent(org.springframework.boot.autoconfigure.AutoConfiguration.class))
                    .as("Class %s in AutoConfiguration.imports should be annotated with @AutoConfiguration", className)
                    .isTrue();
        }
    }

    @Test
    void hibernateEventListenerEnabledByDefaultAndMergesExistingIntegratorProvider() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(HibernatePropertiesCustomizer.class);

            HibernatePropertiesCustomizer customizer = context.getBean(HibernatePropertiesCustomizer.class);
            Integrator customIntegrator = mock(Integrator.class);
            Map<String, Object> props = new HashMap<>();
            props.put("hibernate.integrator_provider", (IntegratorProvider) () -> List.of(customIntegrator));

            customizer.customize(props);

            IntegratorProvider merged = (IntegratorProvider) props.get("hibernate.integrator_provider");
            assertThat(merged.getIntegrators())
                    .hasSize(2)
                    .contains(customIntegrator)
                    .anyMatch(EntityChangeCountingIntegrator.class::isInstance);
        });
    }

    @Test
    void hibernateEventListenerCanBeDisabledViaProperty() {
        contextRunner
                .withPropertyValues("cnl.jpa.entity-change-logging.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(HibernatePropertiesCustomizer.class));
    }

    @Test
    void hibernateEventListenerSkippedWhenHibernateNotOnClasspath() {
        contextRunner
                .withClassLoader(new FilteredClassLoader(IntegratorProvider.class))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(HibernatePropertiesCustomizer.class);
                });
    }

    @Test
    void loggingAspectsDisabledByDefault() {
        contextRunner.run(context -> {
            assertThat(context).doesNotHaveBean(LoggingAspect.MethodCallLoggingAspect.class);
            assertThat(context).doesNotHaveBean(LoggingAspect.AllPublicMethodsLoggingAspect.class);
            assertThat(context).doesNotHaveBean(RequestHeaderSizeLoggingFilter.class);
        });
    }

    @Test
    void methodCallLoggingAspectEnabledWithoutExplicitSizeProperty() {
        contextRunner
                .withPropertyValues("cnl.aop.logging.enabled=true")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(LoggingAspect.MethodCallLoggingAspect.class);
                    assertThat(context).doesNotHaveBean(LoggingAspect.AllPublicMethodsLoggingAspect.class);
                });
    }

    @Test
    void allPublicMethodsLoggingAspectReplacesMethodCallAspectWhenAllIsTrue() {
        contextRunner
                .withPropertyValues("cnl.aop.logging.enabled=true", "cnl.aop.logging.all=true")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(LoggingAspect.MethodCallLoggingAspect.class);
                    assertThat(context).hasSingleBean(LoggingAspect.AllPublicMethodsLoggingAspect.class);
                });
    }

    @Test
    void loggingAspectsSkippedWhenAspectJNotOnClasspath() {
        contextRunner
                .withClassLoader(new FilteredClassLoader(ProceedingJoinPoint.class))
                .withPropertyValues("cnl.aop.logging.enabled=true")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(LoggingAspect.MethodCallLoggingAspect.class);
                    assertThat(context).doesNotHaveBean(LoggingAspect.AllPublicMethodsLoggingAspect.class);
                });
    }

    @Test
    void requestHeaderSizeLoggingFilterOnlyRegisteredInServletWebAppWhenEnabled() {
        contextRunner
                .withPropertyValues("cnl.log.request.enabled=true")
                .run(context -> assertThat(context).doesNotHaveBean(RequestHeaderSizeLoggingFilter.class));

        webContextRunner
                .run(context -> assertThat(context).doesNotHaveBean(RequestHeaderSizeLoggingFilter.class));

        webContextRunner
                .withPropertyValues("cnl.log.request.enabled=true")
                .run(context -> assertThat(context).hasSingleBean(RequestHeaderSizeLoggingFilter.class));
    }

    @Test
    void observabilityBeansInactiveWithoutObservabilityProfile() {
        contextRunner
                .withBean(OpenTelemetry.class, OpenTelemetry::noop)
                .withBean(DataSource.class, () -> mock(DataSource.class))
                .run(context -> {
                    assertThat(context).doesNotHaveBean(InstallOpenTelemetryAppender.class);
                    assertThat(context).doesNotHaveBean(OpenTelemetryTracingAspect.class);
                    assertThat(context).doesNotHaveBean("openTelemetryDataSourcePostProcessor");
                });
    }

    @Test
    void observabilityBeansActiveWithProfilesAndOpenTelemetryBean() {
        contextRunner
                .withPropertyValues("spring.profiles.active=" + Profiles.OBSERVABILITY + "," + Profiles.PERFORMANCE)
                .withBean(OpenTelemetry.class, OpenTelemetry::noop)
                .withBean("testDataSource", DataSource.class, () -> mock(DataSource.class))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(InstallOpenTelemetryAppender.class);
                    assertThat(context).hasSingleBean(OpenTelemetryTracingAspect.class);
                    assertThat(context).hasBean("openTelemetryDataSourcePostProcessor");

                    DataSource ds = context.getBean("testDataSource", DataSource.class);
                    assertThat(ds.getClass().getName()).contains("OpenTelemetryDataSource");
                });
    }

    @Test
    void installOpenTelemetryAppenderActiveWithSpringBootOpenTelemetrySdkAutoConfiguration() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        ObservabilityAutoConfiguration.class,
                        OpenTelemetryDataSourceWrapperConfig.class,
                        OpenTelemetrySdkAutoConfiguration.class,
                        OpenTelemetryLoggingAutoConfiguration.class
                ))
                .withPropertyValues("spring.profiles.active=" + Profiles.OBSERVABILITY)
                .withBean("testDataSource", DataSource.class, () -> mock(DataSource.class))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(OpenTelemetry.class);
                    assertThat(context).hasSingleBean(InstallOpenTelemetryAppender.class);
                    assertThat(context).doesNotHaveBean(OpenTelemetryTracingAspect.class);
                    assertThat(context).hasBean("openTelemetryDataSourcePostProcessor");

                    DataSource ds = context.getBean("testDataSource", DataSource.class);
                    assertThat(ds.getClass().getName()).contains("OpenTelemetryDataSource");
                });
    }

    @Test
    void observabilityBeansGracefullySkippedWhenNoOpenTelemetryBeanPresent() {
        contextRunner
                .withPropertyValues("spring.profiles.active=" + Profiles.OBSERVABILITY + "," + Profiles.PERFORMANCE)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(InstallOpenTelemetryAppender.class);
                    assertThat(context).doesNotHaveBean(OpenTelemetryTracingAspect.class);
                });
    }

    @Test
    void observabilityBeansCanBeDisabledViaProperties() {
        contextRunner
                .withPropertyValues(
                        "spring.profiles.active=" + Profiles.OBSERVABILITY + "," + Profiles.PERFORMANCE,
                        "cnl.observability.datasource-wrapping-enabled=false",
                        "cnl.observability.logback-appender-install-enabled=false",
                        "cnl.observability.tracing-aspect-enabled=false"
                )
                .withBean(OpenTelemetry.class, OpenTelemetry::noop)
                .run(context -> {
                    assertThat(context).doesNotHaveBean(InstallOpenTelemetryAppender.class);
                    assertThat(context).doesNotHaveBean(OpenTelemetryTracingAspect.class);
                    assertThat(context).doesNotHaveBean("openTelemetryDataSourcePostProcessor");
                });
    }

    @Test
    void observabilityBeansSkippedWhenOptionalDependenciesMissing() {
        contextRunner
                .withClassLoader(new FilteredClassLoader(OpenTelemetry.class, JdbcTelemetry.class, OpenTelemetryAppender.class))
                .withPropertyValues("spring.profiles.active=" + Profiles.OBSERVABILITY + "," + Profiles.PERFORMANCE)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(InstallOpenTelemetryAppender.class);
                    assertThat(context).doesNotHaveBean(OpenTelemetryTracingAspect.class);
                    assertThat(context).doesNotHaveBean("openTelemetryDataSourcePostProcessor");
                });
    }
}
