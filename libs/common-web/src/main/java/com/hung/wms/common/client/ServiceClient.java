package com.hung.wms.common.client;

import com.hung.wms.common.exception.AppException;
import java.time.Duration;
import java.util.function.Function;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** lb://name is resolved through Eureka on every call, http:// is called as is. */
public class ServiceClient {
    private static final String LOAD_BALANCED = "lb://";

    private final RestClient client;
    private final String service;
    private final String url;
    private final LoadBalancerClient loadBalancer;

    public ServiceClient(String service, String url, LoadBalancerClient loadBalancer) {
        this.service = service;
        this.url = url;
        this.loadBalancer = loadBalancer;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(1));
        factory.setReadTimeout(Duration.ofSeconds(3));
        client = RestClient.builder().baseUrl(url).requestFactory(factory)
                .requestInterceptor((request, body, execution) -> {
                    // No request in a background job: call without a user token
                    if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
                        String token = attributes.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                        if (token != null) request.getHeaders().set(HttpHeaders.AUTHORIZATION, token);
                    }
                    return execution.execute(request, body);
                }).build();
    }

    public <T> T call(Function<RestClient, T> request) {
        try {
            T result = request.apply(resolveInstance());
            if (result != null) return result;
        } catch (RestClientException ex) {
            throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, service + " is unavailable");
        }
        throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, service + " returned an empty response");
    }

    private RestClient resolveInstance() {
        if (!url.startsWith(LOAD_BALANCED)) return client;
        ServiceInstance instance = loadBalancer.choose(url.substring(LOAD_BALANCED.length()));
        if (instance == null)
            throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, service + " is unavailable");
        return client.mutate().baseUrl(instance.getUri().toString()).build();
    }
}
