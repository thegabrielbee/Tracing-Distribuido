package com.example.server;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.trace.*;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;

import org.apache.coyote.ErrorState;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class RpcServerController {

    private final Tracer tracer = OpenTelemetryConfig.getTracer("rpc-server");

    @GetMapping("/server")
    public String serve(@RequestHeader Map<String, String> headers) {
        Context parentContext = OpenTelemetryConfig.getParentContext(headers);

        Span span = tracer.spanBuilder("rpc-method").setParent(parentContext).startSpan();
        try (Scope scope = span.makeCurrent()) {
            Thread.sleep(100); // Simula trabalho
            if (Math.random() < 0.3) {
                throw new InterruptedException("Simulated error");
            }
            return "Resposta do RPC Server";
        } catch (Exception e) {
            span.recordException(e);
            span.setStatus(StatusCode.ERROR);
            throw new RuntimeException("Erro interno no servidor", e);
        } finally {
            span.end();
        }
    }
}
