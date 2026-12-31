package com.hung.wms.purchaseorder.client;

import com.hung.wms.common.config.PurchasingClientProperties;
import com.hung.wms.common.config.ReceiptProperties;
import com.hung.wms.common.exception.AppException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.common.exception.LotExpiryMismatchException;
import com.hung.wms.purchaseorder.dto.internal.InboundReceipt;
import com.sun.net.httpserver.Headers;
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
    private Headers sent;

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        String url = "http://127.0.0.1:" + server.getAddress().getPort();
        client = new InventoryClient(new PurchasingClientProperties(url, url), new ReceiptProperties("test-key"), null);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void reconciliationSurfacesMismatchedReceiptsAsConflict() {
        respond(409, "application/json", "{}");
        assertThatThrownBy(() -> client.receiptPosted(RECEIPT))
                .isInstanceOf(InvalidStateException.class).hasMessage("receipt.differentPosted");
    }

    @Test
    void sendsReceiptWithoutAUserRequest() {
        respond(200, "text/plain", "po-1");
        client.receive(RECEIPT);
        assertThat(sent.getFirst("X-WMS-Receipt-Key")).isEqualTo("test-key");
        assertThat(sent.containsKey("Authorization")).isFalse();
    }

    @Test
    void lotMismatchIsRecognizedByCode() {
        respond(409, "application/json", "{\"message\":\"Different expiry\",\"code\":\"LOT_EXPIRY_MISMATCH\",\"data\":{\"lotNumber\":\"LOT-1\",\"productId\":\"p-1\"}}");
        assertThatThrownBy(() -> client.receive(RECEIPT))
                .isInstanceOf(LotExpiryMismatchException.class).hasMessage("lot.expiryMismatch [LOT-1, p-1]");
    }

    @Test
    void otherConflictsStayUnconfirmed() {
        respond(409, "application/json", "{\"message\":\"Other\",\"data\":{\"lotNumber\":\"LOT-1\"}}");
        assertThatThrownBy(() -> client.receive(RECEIPT)).isInstanceOfSatisfying(AppException.class,
                ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    private void respond(int status, String type, String body) {
        server.createContext("/internal/receipts", exchange -> {
            try (exchange) {
                sent = exchange.getRequestHeaders();
                exchange.getRequestBody().readAllBytes();
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", type);
                exchange.sendResponseHeaders(status, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
    }
}
