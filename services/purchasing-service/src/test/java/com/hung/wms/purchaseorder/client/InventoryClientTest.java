package com.hung.wms.purchaseorder.client;

import com.hung.wms.common.config.PurchasingClientProperties;
import com.hung.wms.common.exception.AppException;
import com.hung.wms.purchaseorder.dto.internal.InboundReceipt;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InventoryClientTest {
    private static final InboundReceipt RECEIPT = new InboundReceipt("po-1", "w-1", "user-1", "staff", List.of());

    private HttpServer server;
    private InventoryClient client;

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        String url = "http://127.0.0.1:" + server.getAddress().getPort();
        client = new InventoryClient(new PurchasingClientProperties(url, url), null);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void readsThePostedReceipt() {
        respond(200, "{\"orderId\":\"po-1\",\"warehouseId\":\"w-1\",\"userId\":\"user-1\",\"username\":\"staff\",\"items\":[]}");
        assertThat(client.findReceipt("po-1")).contains(RECEIPT);
    }

    @Test
    void notFoundMeansNothingWasPosted() {
        respond(404, "{}");
        assertThat(client.findReceipt("po-1")).isEmpty();
    }

    // Reading any other error as "not posted" would reopen an order that is already in stock
    @Test
    void otherErrorsAreNotAnAnswer() {
        respond(500, "{}");
        assertThatThrownBy(() -> client.findReceipt("po-1")).isInstanceOfSatisfying(AppException.class,
                ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    private void respond(int status, String body) {
        server.createContext("/internal/receipts/po-1", exchange -> {
            try (exchange) {
                exchange.getRequestBody().readAllBytes();
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
    }
}
