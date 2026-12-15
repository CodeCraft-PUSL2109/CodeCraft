package com.codecraft.gateway.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class RequestLoggingFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long startNanos = System.nanoTime();
        String requestId = RequestLog.pickId(exchange.getRequest().getHeaders().getFirst(RequestLog.HEADER));

        ServerHttpRequest request = exchange.getRequest().mutate()
                .header(RequestLog.HEADER, requestId)
                .build();
        exchange.getResponse().getHeaders().set(RequestLog.HEADER, requestId);
        ServerWebExchange withId = exchange.mutate().request(request).build();

        return chain.filter(withId).doFinally(signal -> {
            HttpStatusCode status = withId.getResponse().getStatusCode();
            long millis = (System.nanoTime() - startNanos) / 1_000_000;
            log.info(RequestLog.line(requestId, request.getMethod().name(), request.getPath().value(),
                    status == null ? 0 : status.value(), millis));
        });
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
