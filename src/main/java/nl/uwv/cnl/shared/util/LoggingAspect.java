package nl.uwv.cnl.shared.util;

import jakarta.annotation.PostConstruct;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.jspecify.annotations.NonNull;
import org.slf4j.event.Level;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * This class acts as a container for our logging aspect components.
 * It is not a bean itself.
 */
@Slf4j
@UtilityClass
@SuppressWarnings("unused")
public class LoggingAspect {

    /**
     * A base class for our aspects to share the common logging logic.
     */
    abstract static class BaseLoggingAspect {

        protected Object logCall(ProceedingJoinPoint joinPoint, int size, Level level) throws Throwable {
            final Instant start = Instant.now();
            final String methodName = joinPoint.getSignature().toShortString();
            final Object[] args = joinPoint.getArgs();

            log.atLevel(level).log(">> {} with args: {}", methodName, args);

            Object result;
            try {
                result = joinPoint.proceed();
            } catch (Throwable t) {
                log.error("<< Exception in {}:", methodName, t);
                throw t;
            }

            final Duration duration = Duration.between(start, Instant.now());
            if (size == 0) {
                log.atLevel(level).log("<< {} - took {} ms", methodName, duration.toMillis());
            } else {
                log.atLevel(level).log("<< {} - took {} ms, result: {}", methodName, duration.toMillis(), toTruncatedString(result, size));
            }

            return result;
        }

        /**
         * Converts an object to its string representation, truncated to a max length.
         */
        private String toTruncatedString(Object obj, int maxLength) {
            if (obj == null) {
                return "<null>";
            }

            String str = obj.toString();
            if (maxLength < 0 || str.length() <= maxLength) {
                return str;
            }
            return str.substring(0, maxLength) + "... (truncated)";
        }
    }

    /**
     * This aspect handles logging for methods or classes explicitly annotated with @LogMethodCall.
     */
    @Aspect
    @Component
    @Conditional(MultiplePropertyCondition.class)
    public static class MethodCallLoggingAspect extends BaseLoggingAspect {

        @Value("${cnl.aop.logging.size}")
        private int size;

        @Value("${cnl.aop.logging.classes:}")
        private List<String> classes;

        private Set<String> allowedClassesSet;

        @PostConstruct
        void init() {
            log.info("MethodCallLoggingAspect active");
            if (!log.isInfoEnabled()) {
                log.warn("MethodCallLoggingAspect activated, but no logging visible due to wrong logging configuration.");
            }
            if (classes != null) {
                allowedClassesSet = classes.stream()
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .collect(Collectors.toSet());
            } else {
                allowedClassesSet = Collections.emptySet();
            }
        }

        @Around("@within(LogMethodCall) || @annotation(LogMethodCall)")
        public Object logMethodCall(ProceedingJoinPoint joinPoint) throws Throwable {
            org.aspectj.lang.reflect.MethodSignature signature = (org.aspectj.lang.reflect.MethodSignature) joinPoint.getSignature();
            java.lang.reflect.Method method = signature.getMethod();
            Class<?> declaringType = signature.getDeclaringType();

            LogMethodCall methodAnnotation = method.getAnnotation(LogMethodCall.class);
            // If the annotation is not found on the declared method (which can happen when using
            // JDK dynamic proxies if the annotation is on the implementation class rather than the interface),
            // we search for the annotation on the concrete class's method.
            if (methodAnnotation == null && joinPoint.getTarget() != null) {
                try {
                    java.lang.reflect.Method targetMethod = joinPoint.getTarget().getClass()
                            .getMethod(method.getName(), method.getParameterTypes());
                    methodAnnotation = targetMethod.getAnnotation(LogMethodCall.class);
                } catch (NoSuchMethodException e) {
                    // Fallback to declaring type signature
                }
            }

            boolean enabled = false;
            if (methodAnnotation != null) {
                enabled = methodAnnotation.value();
            } else {
                LogMethodCall classAnnotation = null;
                if (joinPoint.getTarget() != null) {
                    classAnnotation = joinPoint.getTarget().getClass().getAnnotation(LogMethodCall.class);
                }
                if (classAnnotation == null) {
                    classAnnotation = declaringType.getAnnotation(LogMethodCall.class);
                }
                if (classAnnotation != null) {
                    enabled = classAnnotation.value();
                }
            }

            if (enabled && isLoggingEnabledFor(declaringType)) {
                return logCall(joinPoint, size, Level.INFO);
            }
            return joinPoint.proceed();
        }

        boolean isLoggingEnabledFor(Class<?> declaringType) {
            if (CollectionUtils.isEmpty(allowedClassesSet)) {
                return true;
            }
            String fqdn = declaringType.getName();
            String simpleName = declaringType.getSimpleName();

            for (String pattern : allowedClassesSet) {
                if (pattern.contains("*")) {
                    // Convert simple wildcard (e.g., "nl.uwv.cnl..*") into a regex representation
                    String regex = pattern.replace(".", "\\.").replace("*", ".*");
                    if (fqdn.matches(regex) || simpleName.matches(regex)) {
                        return true;
                    }
                } else if (pattern.equals(fqdn) || pattern.equals(simpleName)) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * This aspect handles logging for ALL public methods within the application's packages.
     */
    @Aspect
    @Component
    @ConditionalOnProperty(prefix = "cnl.aop.logging", name = "enabled", havingValue = "true")
    @ConditionalOnProperty(prefix = "cnl.aop.logging", name = "all", havingValue = "true")
    public static class AllPublicMethodsLoggingAspect extends BaseLoggingAspect {

        @Value("${cnl.aop.logging.size}")
        private int size;

        @PostConstruct
        void init() {
            log.info("AllPublicMethodsLoggingAspect active");
            if (!log.isDebugEnabled()) {
                log.warn("AllPublicMethodsLoggingAspect activated, but no logging visible due to wrong logging configuration.");
            }
        }

        @Around("execution(public * nl.uwv.cnl..*(..))")
        public Object logAllPublicMethods(ProceedingJoinPoint joinPoint) throws Throwable {
            return logCall(joinPoint, size, Level.DEBUG);
        }
    }

    static class MultiplePropertyCondition implements Condition {
        @Override
        public boolean matches(ConditionContext context, @NonNull AnnotatedTypeMetadata metadata) {
            String enabled = context.getEnvironment().getProperty("cnl.aop.logging.enabled");
            String all = context.getEnvironment().getProperty("cnl.aop.logging.all");
            return Boolean.parseBoolean(enabled) && !Boolean.parseBoolean(all);
        }
    }
}
