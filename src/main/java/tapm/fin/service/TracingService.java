package tapm.fin.service;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Сервис для создания трейсов OpenTelemetry
 */
@Service
@RequiredArgsConstructor
public class TracingService {

    private final Tracer tracer;

    /**
     * Создает span для этапа парсинга
     */
    public <T> T traceParsingStage(String stageName, String sourceUrl, java.util.function.Supplier<T> operation) {
        Span span = tracer.spanBuilder("parsing." + stageName)
                .setAttribute("source.url", sourceUrl)
                .setAttribute("stage", stageName)
                .startSpan();

        try (Scope scope = span.makeCurrent()) {
            return operation.get();
        } catch (Exception e) {
            span.recordException(e);
            span.setAttribute("error", true);
            span.setAttribute("error.message", e.getMessage());
            throw e;
        } finally {
            span.end();
        }
    }

    /**
     * Создает span для этапа парсинга без возвращаемого значения
     */
    public void traceParsingStage(String stageName, String sourceUrl, Runnable operation) {
        Span span = tracer.spanBuilder("parsing." + stageName)
                .setAttribute("source.url", sourceUrl)
                .setAttribute("stage", stageName)
                .startSpan();

        try (Scope scope = span.makeCurrent()) {
            operation.run();
        } catch (Exception e) {
            span.recordException(e);
            span.setAttribute("error", true);
            span.setAttribute("error.message", e.getMessage());
            throw e;
        } finally {
            span.end();
        }
    }
}
