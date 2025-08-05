package com.example.client;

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

    private final Tracer tracer = OpenTelemetryConfig.getTracer("client");

    @GetMapping("/client")
    public String handleRequest(@RequestHeader Map<String, String> headers) throws IOException {
        Span span = tracer.spanBuilder("client-start").startSpan();
        Response response;
        try (Scope scope = span.makeCurrent()) {
            OkHttpClient client = new OkHttpClient();
            Request.Builder requestBuilder = new Request.Builder().url("http://gateway:8080/gateway");

            TextMapSetter<Request.Builder> setter = new TextMapSetter<>() {
                @Override
                public void set(Request.Builder carrier, String key, String value) {
                    if (carrier != null) {
                        carrier.addHeader(key, value);
                    }
                }
            };

            GlobalOpenTelemetry.getPropagators().getTextMapPropagator()
                .inject(Context.current(), requestBuilder, setter);

            response = client.newCall(requestBuilder.build()).execute();
            if (!response.isSuccessful()) {
                throw new RuntimeException("Erro ao chamar servidor: HTTP " + response.message());
            }
        } catch (Exception e) {
            span.recordException(e);
            span.setStatus(StatusCode.ERROR);
            return String.format("Erro interno no servidor: %s", e.getMessage());
        } finally {
            span.end();
        }
        return response.body().string();
    }
}
