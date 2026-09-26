package nl.uwv.cnl.shared.util.observability;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import lombok.extern.slf4j.Slf4j;
import nl.uwv.cnl.shared.util.Profiles;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Aspect
@Profile(Profiles.OBSERVABILITY + " & " + Profiles.PERFORMANCE)
@Component
@Slf4j
@Lazy(false)
public class OpenTelemetryTracingAspect {

    private final Tracer tracer;

    public OpenTelemetryTracingAspect(
            OpenTelemetry openTelemetry,
            @Value("${spring.application.name:cms}") String applicationName) {
        this.tracer = openTelemetry.getTracer(applicationName);
        log.info("OpenTelemetryTracingAspect installed for application '{}'", applicationName);
    }

    // Target packages starting with nl, excluding observability infrastructure
    @Pointcut("within(nl..*) && !within(nl.uwv.cnl.shared.util.observability..*)")
    public void withinNlPackage() {}

    // Target Spring Stereotype components
    @Pointcut("within(@org.springframework.stereotype.Component *) || " +
            "within(@org.springframework.stereotype.Service *) || " +
            "within(@org.springframework.stereotype.Repository *) || " +
            "within(@org.springframework.stereotype.Controller *) || " +
            "within(@org.springframework.web.bind.annotation.RestController *)")
    public void springStereotypeBeans() {}

    @Pointcut("execution(* equals(..)) || " +
            "execution(* hashCode()) || " +
            "execution(* toString()) || " +
            "execution(* canEqual(..))")
    public void baseObjectMethods() {}

    // Intercept all public executions matching both conditions
    @Around("withinNlPackage() && springStereotypeBeans() && execution(public * *(..)) && !baseObjectMethods()")
    public Object traceMethod(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        final String className = signature.getDeclaringType().getSimpleName();
        final String methodName = signature.getName();
        final String spanName = className + "." + methodName;

        Span span = tracer.spanBuilder(spanName)
                .setSpanKind(SpanKind.INTERNAL)
                .setAttribute("code.namespace", signature.getDeclaringTypeName())
                .setAttribute("code.function", methodName)
                .startSpan();

        try (Scope ignored = span.makeCurrent()) {
            return joinPoint.proceed();
        } catch (Throwable throwable) {
            span.recordException(throwable);
            String errorMessage = throwable.getMessage() != null ? throwable.getMessage() : throwable.getClass().getSimpleName();
            span.setStatus(StatusCode.ERROR, errorMessage);
            throw throwable;
        } finally {
            span.end();
        }
    }
}
