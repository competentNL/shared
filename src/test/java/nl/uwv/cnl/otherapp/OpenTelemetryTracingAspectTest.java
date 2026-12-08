package nl.uwv.cnl.otherapp;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanBuilder;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import nl.uwv.cnl.shared.util.observability.OpenTelemetryTracingAspect;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.stereotype.Service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class OpenTelemetryTracingAspectTest {

    @Test
    void tracesNonCmsCompetentNlServiceMethods() {
        OpenTelemetry openTelemetry = mock(OpenTelemetry.class);
        Tracer tracer = mock(Tracer.class);
        SpanBuilder spanBuilder = mock(SpanBuilder.class);
        Span span = mock(Span.class);
        Scope scope = mock(Scope.class);

        when(openTelemetry.getTracer("other-app")).thenReturn(tracer);
        when(tracer.spanBuilder("SampleCnlService.compute")).thenReturn(spanBuilder);
        when(spanBuilder.setSpanKind(SpanKind.INTERNAL)).thenReturn(spanBuilder);
        when(spanBuilder.setAttribute(anyString(), anyString())).thenReturn(spanBuilder);
        when(spanBuilder.startSpan()).thenReturn(span);
        when(span.makeCurrent()).thenReturn(scope);

        OpenTelemetryTracingAspect aspect = new OpenTelemetryTracingAspect(openTelemetry, "other-app");
        AspectJProxyFactory factory = new AspectJProxyFactory(new SampleCnlService());
        factory.addAspect(aspect);
        SampleCnlService proxy = factory.getProxy();

        assertThat(proxy.compute()).isEqualTo("ok");

        verify(spanBuilder).setAttribute("code.namespace", SampleCnlService.class.getName());
        verify(spanBuilder).setAttribute("code.function", "compute");
        verify(span).end();
        verify(scope).close();
    }

    @Test
    void recordsExceptionAndErrorStatusOnFailure() {
        OpenTelemetry openTelemetry = mock(OpenTelemetry.class);
        Tracer tracer = mock(Tracer.class);
        SpanBuilder spanBuilder = mock(SpanBuilder.class);
        Span span = mock(Span.class);
        Scope scope = mock(Scope.class);

        when(openTelemetry.getTracer("application")).thenReturn(tracer);
        when(tracer.spanBuilder("SampleCnlService.fail")).thenReturn(spanBuilder);
        when(spanBuilder.setSpanKind(SpanKind.INTERNAL)).thenReturn(spanBuilder);
        when(spanBuilder.setAttribute(anyString(), anyString())).thenReturn(spanBuilder);
        when(spanBuilder.startSpan()).thenReturn(span);
        when(span.makeCurrent()).thenReturn(scope);

        // Blank name should default to "application" (not "cms")
        OpenTelemetryTracingAspect aspect = new OpenTelemetryTracingAspect(openTelemetry, "  ");
        AspectJProxyFactory factory = new AspectJProxyFactory(new SampleCnlService());
        factory.addAspect(aspect);
        SampleCnlService proxy = factory.getProxy();

        assertThatThrownBy(proxy::fail)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("boom");

        verify(openTelemetry).getTracer("application");
        verify(span).recordException(any(IllegalStateException.class));
        verify(span).setStatus(StatusCode.ERROR, "boom");
        verify(span).end();
    }

    @Service
    public static class SampleCnlService {
        public String compute() {
            return "ok";
        }

        public void fail() {
            throw new IllegalStateException("boom");
        }
    }
}
