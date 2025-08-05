package com.example.client;

import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.trace.Tracer;
import java.util.Map;
import io.opentelemetry.context.propagation.TextMapGetter;
import io.opentelemetry.context.Context;

public class OpenTelemetryConfig {
    
    public static Tracer getTracer(String name) {
        return GlobalOpenTelemetry.getTracer(name);
    }
    
    public static Context getParentContext(Map<String, String> headers) {
        return GlobalOpenTelemetry.getPropagators()
        .getTextMapPropagator()
        .extract(Context.current(), headers, new TextMapGetter<Map<String, String>>() {
            @Override
            public Iterable<String> keys(Map<String, String> carrier) {
                return carrier.keySet();
            }

            @Override
            public String get(Map<String, String> carrier, String key) {
                return carrier.get(key);
            }
        });
    }
}

