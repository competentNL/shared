package nl.uwv.cnl.shared.util;

import jakarta.annotation.PostConstruct;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.jspecify.annotations.NonNull;
import org.slf4j.event.Level;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.util.CollectionUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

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
     * This aspect handles logging for methods or classes explicitly annotated with {@link LogMethodCall}.
     */
    @Aspect
    public static class MethodCallLoggingAspect extends BaseLoggingAspect {

        private int size = 0;

        private List<String> classes = Collections.emptyList();

        private Set<String> exactAllowedClasses = Collections.emptySet();
        private List<Pattern> wildcardAllowedPatterns = Collections.emptyList();

        public MethodCallLoggingAspect() {
        }

        public MethodCallLoggingAspect(int size, List<String> classes) {
            this.size = size;
            this.classes = classes != null ? classes : Collections.emptyList();
        }

        @PostConstruct
        void init() {
            log.info("MethodCallLoggingAspect active");
            if (!log.isInfoEnabled()) {
                log.warn("MethodCallLoggingAspect activated, but no logging visible due to wrong logging configuration.");
            }
            Set<String> exact = new HashSet<>();
            List<Pattern> patterns = new ArrayList<>();
            if (classes != null) {
                for (String raw : classes) {
                    if (raw == null) {
                        continue;
                    }
                    String trimmed = raw.trim();
                    if (trimmed.isEmpty()) {
                        continue;
                    }
                    if (trimmed.contains("*")) {
                        patterns.add(compileWildcardPattern(trimmed));
                    } else {
                        exact.add(trimmed);
                    }
                }
            }
            exactAllowedClasses = exact;
            wildcardAllowedPatterns = patterns;
        }

        private static Pattern compileWildcardPattern(String wildcard) {
            StringBuilder regex = new StringBuilder("^");
            int start = 0;
            int idx;
            while ((idx = wildcard.indexOf('*', start)) != -1) {
                if (idx > start) {
                    regex.append(Pattern.quote(wildcard.substring(start, idx)));
                }
                regex.append(".*");
                start = idx + 1;
            }
            if (start < wildcard.length()) {
                regex.append(Pattern.quote(wildcard.substring(start)));
            }
            regex.append('$');
            return Pattern.compile(regex.toString());
        }

        @Around("@within(nl.uwv.cnl.shared.util.LogMethodCall) || @annotation(nl.uwv.cnl.shared.util.LogMethodCall)")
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
            if (CollectionUtils.isEmpty(exactAllowedClasses) && CollectionUtils.isEmpty(wildcardAllowedPatterns)) {
                return true;
            }
            String fqdn = declaringType.getName();
            String simpleName = declaringType.getSimpleName();

            if (exactAllowedClasses.contains(fqdn) || exactAllowedClasses.contains(simpleName)) {
                return true;
            }
            for (Pattern pattern : wildcardAllowedPatterns) {
                if (pattern.matcher(fqdn).matches() || pattern.matcher(simpleName).matches()) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * This aspect handles logging for ALL public methods within {@code nl.uwv.cnl} application packages
     * (excluding {@code nl.uwv.cnl.shared}).
     */
    @Aspect
    public static class AllPublicMethodsLoggingAspect extends BaseLoggingAspect {

        private int size = 0;

        public AllPublicMethodsLoggingAspect() {
        }

        public AllPublicMethodsLoggingAspect(int size) {
            this.size = size;
        }

        @PostConstruct
        void init() {
            log.info("AllPublicMethodsLoggingAspect active");
            if (!log.isDebugEnabled()) {
                log.warn("AllPublicMethodsLoggingAspect activated, but no logging visible due to wrong logging configuration.");
            }
        }

        @Around("execution(public * nl.uwv.cnl..*(..)) && !within(nl.uwv.cnl.shared..*)")
        public Object logAllPublicMethods(ProceedingJoinPoint joinPoint) throws Throwable {
            return logCall(joinPoint, size, Level.DEBUG);
        }
    }

    public static class MultiplePropertyCondition implements Condition {
        @Override
        public boolean matches(ConditionContext context, @NonNull AnnotatedTypeMetadata metadata) {
            String enabled = context.getEnvironment().getProperty("cnl.aop.logging.enabled");
            String all = context.getEnvironment().getProperty("cnl.aop.logging.all");
            return Boolean.parseBoolean(enabled) && !Boolean.parseBoolean(all);
        }
    }
}
