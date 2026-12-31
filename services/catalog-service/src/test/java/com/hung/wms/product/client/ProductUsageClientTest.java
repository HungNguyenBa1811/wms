package com.hung.wms.product.client;

import com.hung.wms.common.config.CatalogClientProperties;
import com.hung.wms.common.exception.AppException;
import com.hung.wms.product.enums.ProductUsage;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProductUsageClientTest {
    private final LoadBalancerClient loadBalancer = mock(LoadBalancerClient.class);
    private HttpServer server;
    private String url;
    private ProductUsageClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        url = "http://127.0.0.1:" + server.getAddress().getPort();
        client = new ProductUsageClient(new CatalogClientProperties(url, url), loadBalancer);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer test-token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void close() {
        RequestContextHolder.resetRequestAttributes();
        server.stop(0);
    }

    @Test
    void forwardsCallerTokenAndReadsPendingOrder() {
        respond(200, "\"PENDING_ORDER\"");
        assertThat(client.usage("product-1")).isEqualTo(ProductUsage.PENDING_ORDER);
    }

    @Test
    void unavailablePurchasingCannotAuthorizeDeletion() {
        respond(500, "{}");
        assertUnavailable();
    }

    @Test
    void emptySuccessCannotAuthorizeDeletion() {
        respond(204, "");
        assertUnavailable();
    }

    @Test
    void unknownUsageCannotAuthorizeDeletion() {
        respond(200, "\"NEW_STATUS\"");
        assertUnavailable();
    }

    @Test
    void noOpenOrdersStillRequiresInventoryToBeAvailable() {
        respond(200, "\"UNUSED\"");
        // The fake service has no stock route, so the second check fails.
        assertUnavailable();
    }

    @Test
    void picksInstanceFromRegistryForLoadBalancedUrl() {
        respond(200, "\"PENDING_ORDER\"");
        ServiceInstance instance = mock(ServiceInstance.class);
        when(instance.getUri()).thenReturn(URI.create(url));
        when(loadBalancer.choose("purchasing-service")).thenReturn(instance);
        client = loadBalancedClient();
        assertThat(client.usage("product-1")).isEqualTo(ProductUsage.PENDING_ORDER);
    }

    @Test
    void noRegisteredInstanceCannotAuthorizeDeletion() {
        client = loadBalancedClient();
        assertUnavailable();
    }

    private ProductUsageClient loadBalancedClient() {
        return new ProductUsageClient(
                new CatalogClientProperties("lb://purchasing-service", "lb://inventory-service"), loadBalancer);
    }

    private void assertUnavailable() {
        assertThatThrownBy(() -> client.usage("product-1"))
                .isInstanceOfSatisfying(AppException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    private void respond(int status, String body) {
        server.createContext("/internal/products/product-1/usage", exchange -> {
            try (exchange) {
                if (!"Bearer test-token".equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                    exchange.sendResponseHeaders(401, -1);
                    return;
                }
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
                if (bytes.length > 0) exchange.getResponseBody().write(bytes);
            }
        });
    }
}
