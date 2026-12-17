package com.hung.wms.common.client;

import com.hung.wms.common.exception.AppException;
import java.time.Duration;
import java.util.function.Function;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Synchronous calls on behalf of the authenticated caller. Never cache a user's JWT in a client. */
public class ServiceClient {
    private final RestClient client;
    private final String service;

    public ServiceClient(String service, String url) {
        this.service = service;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(1));
        factory.setReadTimeout(Duration.ofSeconds(3));
        client = RestClient.builder().baseUrl(url).requestFactory(factory)
                .requestInterceptor((request, body, execution) -> {
                    var attributes = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
                    String token = attributes.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                    if (token != null) request.getHeaders().set(HttpHeaders.AUTHORIZATION, token);
                    return execution.execute(request, body);
                }).build();
    }

    public <T> T call(Function<RestClient, T> request) {
        try {
            T result = request.apply(client);
            if (result != null) return result;
        } catch (RestClientException ex) {
            throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, service + " is unavailable");
        }
        throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, service + " returned an empty response");
    }
}
