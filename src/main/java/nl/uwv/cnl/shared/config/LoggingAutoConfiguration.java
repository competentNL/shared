package nl.uwv.cnl.shared.config;

import jakarta.servlet.http.HttpServletRequest;
import nl.uwv.cnl.shared.util.LoggingAspect;
import nl.uwv.cnl.shared.util.RequestHeaderSizeLoggingFilter;
import org.aspectj.lang.ProceedingJoinPoint;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Auto-configuration for CompetentNL AOP method call logging and HTTP request header size logging.
 */
@AutoConfiguration
@EnableConfigurationProperties({
        CnlLoggingProperties.class,
        CnlRequestLoggingProperties.class,
        CnlStartupProperties.class
})
public class LoggingAutoConfiguration {

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(ProceedingJoinPoint.class)
    static class AopLoggingConfiguration {

        @Bean
        @Conditional(LoggingAspect.MultiplePropertyCondition.class)
        @ConditionalOnMissingBean
        LoggingAspect.MethodCallLoggingAspect methodCallLoggingAspect(CnlLoggingProperties properties) {
            return new LoggingAspect.MethodCallLoggingAspect(properties.getSize(), properties.getClasses());
        }

        @Bean
        @ConditionalOnProperty(prefix = "cnl.aop.logging", name = "enabled", havingValue = "true")
        @ConditionalOnProperty(prefix = "cnl.aop.logging", name = "all", havingValue = "true")
        @ConditionalOnMissingBean
        LoggingAspect.AllPublicMethodsLoggingAspect allPublicMethodsLoggingAspect(CnlLoggingProperties properties) {
            return new LoggingAspect.AllPublicMethodsLoggingAspect(properties.getSize());
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    @ConditionalOnClass({OncePerRequestFilter.class, HttpServletRequest.class})
    static class WebRequestLoggingConfiguration {

        @Bean
        @ConditionalOnProperty(prefix = "cnl.log.request", name = "enabled", havingValue = "true")
        @ConditionalOnMissingBean
        RequestHeaderSizeLoggingFilter requestHeaderSizeLoggingFilter() {
            return new RequestHeaderSizeLoggingFilter();
        }
    }
}
