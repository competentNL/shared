package nl.uwv.cnl.shared.util.observability;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;

@Aspect
@Slf4j
public class OpenTelemetryTracingAspect {

    private final Tracer tracer;

    public OpenTelemetryTracingAspect(OpenTelemetry openTelemetry, String applicationName) {
        String effectiveName = (applicationName == null || applicationName.isBlank()) ? "application" : applicationName;
        this.tracer = openTelemetry.getTracer(effectiveName);
        log.info("OpenTelemetryTracingAspect installed for application '{}'", effectiveName);
    }

    // Target CompetentNL application packages, excluding shared and observability infrastructure
    @Pointcut("within(nl.uwv.cnl..*) && !within(nl.uwv.cnl.shared..*) && !within(nl.uwv.cnl..observability..*)")
    public void withinNlPackage() {
    }

    // Target Spring Stereotype components
    @Pointcut("within(@org.springframework.stereotype.Component *) || " +
            "within(@org.springframework.stereotype.Service *) || " +
            "within(@org.springframework.stereotype.Repository *) || " +
            "within(@org.springframework.stereotype.Controller *) || " +
            "within(@org.springframework.web.bind.annotation.RestController *)")
    public void springStereotypeBeans() {
    }

    @Pointcut("execution(* equals(..)) || " +
            "execution(* hashCode()) || " +
            "execution(* toString()) || " +
            "execution(* canEqual(..))")
    public void baseObjectMethods() {
    }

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
