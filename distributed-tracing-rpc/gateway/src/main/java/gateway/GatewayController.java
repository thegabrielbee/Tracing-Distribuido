package com.example.gateway;

import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.trace.*;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import io.opentelemetry.context.propagation.TextMapGetter;
import io.opentelemetry.context.propagation.TextMapSetter;
import okhttp3.*;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
public class GatewayController {

    private final Tracer tracer = OpenTelemetryConfig.getTracer("gateway");

    @GetMapping("/gateway")
    public String handleRequest(@RequestHeader Map<String, String> headers) {
        TextMapGetter<Map<String, String>> getter = new TextMapGetter<Map<String, String>>() {
            @Override
            public Iterable<String> keys(Map<String, String> carrier) {
                return carrier.keySet();
            }

            @Override
            public String get(Map<String, String> carrier, String key) {
                if (carrier == null) {
                    return null;
                }
                return carrier.get(key);
            }
        };
        
        Context parentContext = OpenTelemetryConfig.getParentContext(headers);

        Span span = tracer.spanBuilder("gateway-forward").setParent(parentContext).startSpan();
        try (Scope scope = span.makeCurrent()) {
            OkHttpClient client = new OkHttpClient();
            Request.Builder requestBuilder = new Request.Builder().url("http://server:8081/server");

            TextMapSetter<Request.Builder> setter = Request.Builder::addHeader;
            GlobalOpenTelemetry.getPropagators()
                .getTextMapPropagator()
                .inject(Context.current(), requestBuilder, setter);

            Response response = client.newCall(requestBuilder.build()).execute();
            if (!response.isSuccessful()) {
                throw new RuntimeException("Erro ao chamar servidor: HTTP " + response.message());
            }
            return "Gateway → " + response.body().string();
        } catch (Exception e) {
            span.recordException(e);
            span.setStatus(StatusCode.ERROR);
            throw new RuntimeException("Erro interno no servidor", e);
        } finally {
            span.end();
        }
    }
}
