package com.hung.wms.gateway;

import com.sun.net.httpserver.HttpServer;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Gateway with 4 fake downstream services (JDK HttpServer): checks the routing and that a bad token is stopped
 * at the gateway with 401 (the downstream never sees the request).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("API Gateway: routing + JWT")
class ApiGatewayRoutingTest {
    // Same dummy key as application-test.yaml, never use it outside tests
    private static final String SECRET =
            "dGVzdC1vbmx5LWp3dC1zZWNyZXQtZm9yLXdtcy11bml0LXRlc3RzLW5vdC1mb3ItcHJvZHVjdGlvbi11c2UhIQ==";

    private static final List<String> identityCalls = new CopyOnWriteArrayList<>();
    private static final List<String> purchasingCalls = new CopyOnWriteArrayList<>();
    private static final List<String> catalogCalls = new CopyOnWriteArrayList<>();
    private static final HttpServer catalog = fakeService("catalog", catalogCalls);
    private static final List<String> inventoryCalls = new CopyOnWriteArrayList<>();
    private static final HttpServer inventory = fakeService("inventory", inventoryCalls);
    private static final HttpServer identity = fakeService("identity", identityCalls);
    private static final HttpServer purchasing = fakeService("purchasing", purchasingCalls);

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void routes(DynamicPropertyRegistry registry) {
        registry.add("wms.services.catalog-url", () -> "http://localhost:" + catalog.getAddress().getPort());
        registry.add("wms.services.inventory-url", () -> "http://localhost:" + inventory.getAddress().getPort());
        registry.add("wms.services.identity-url", () -> "http://localhost:" + identity.getAddress().getPort());
        registry.add("wms.services.purchasing-url", () -> "http://localhost:" + purchasing.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        catalog.stop(0);
        inventory.stop(0);
        identity.stop(0);
        purchasing.stop(0);
    }

    @BeforeEach
    void clear() {
        catalogCalls.clear();
        inventoryCalls.clear();
        identityCalls.clear();
        purchasingCalls.clear();
    }

    @Test
    @DisplayName("/api/auth/login không cần token -> chuyển sang identity-service")
    void authGoesToIdentityWithoutToken() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(content().string("identity"));
        assertThat(identityCalls).containsExactly("POST /api/auth/login");
        assertThat(purchasingCalls).isEmpty();
        assertThat(catalogCalls).isEmpty();
    }

    @Test
    @DisplayName("token hỏng gửi kèm /api/auth/login vẫn qua (bị bỏ qua, không chặn)")
    void brokenTokenIgnoredOnAuth() throws Exception {
        mockMvc.perform(post("/api/auth/login").header("Authorization", "Bearer broken.token")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        assertThat(identityCalls).hasSize(1);
    }

    @Test
    @DisplayName("/api/auth/register không token -> 401 ở gateway, identity không nhận request")
    void registerWithoutTokenStoppedAtGateway() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        assertThat(identityCalls).isEmpty();
    }

    @Test
    @DisplayName("không token -> 401 ErrorResponse ngay ở gateway, purchasing không nhận request")
    void missingTokenStoppedAtGateway() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication is required"))
                .andExpect(jsonPath("$.path").value("/api/products"));
        mockMvc.perform(get("/api/products").header("Accept-Language", "vi"))
                .andExpect(jsonPath("$.message").value("Bạn cần đăng nhập"));
        assertThat(purchasingCalls).isEmpty();
        assertThat(catalogCalls).isEmpty();
    }

    @Test
    @DisplayName("token sai chữ ký / hết hạn -> 401 ở gateway")
    void invalidTokenStoppedAtGateway() throws Exception {
        String foreign = Jwts.builder().subject("admin").claim("role", "ADMIN").claim("uid", "user-1")
                .signWith(Jwts.SIG.HS512.key().build()).compact();
        String expired = token(-1_000);

        mockMvc.perform(get("/api/products").header("Authorization", "Bearer " + foreign))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/products").header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized());
        assertThat(purchasingCalls).isEmpty();
        assertThat(catalogCalls).isEmpty();
    }

    @Test
    @DisplayName("token hợp lệ -> chuyển sang purchasing, giữ nguyên path, query và header Authorization")
    void validTokenForwardedToPurchasing() throws Exception {
        String token = token(60_000);

        mockMvc.perform(get("/api/purchase-orders").queryParam("status", "PENDING").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string("purchasing"));
        assertThat(purchasingCalls).containsExactly("GET /api/purchase-orders?status=PENDING Bearer " + token);
        assertThat(identityCalls).isEmpty();
    }

    @Test
    void suppliersAndReceiptRetryGoOnlyToPurchasing() throws Exception {
        String auth = "Bearer " + token(60_000);
        mockMvc.perform(get("/api/suppliers").header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(content().string("purchasing"));
        mockMvc.perform(post("/api/purchase-orders/po-1/receive/retry").header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(content().string("purchasing"));
        mockMvc.perform(get("/internal/products/p-1/usage").header("Authorization", auth))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/internal/warehouses/w-1/in-use").header("Authorization", auth))
                .andExpect(status().isNotFound());
        assertThat(purchasingCalls).containsExactly("GET /api/suppliers " + auth,
                "POST /api/purchase-orders/po-1/receive/retry " + auth);
        assertThat(catalogCalls).isEmpty();
        assertThat(inventoryCalls).isEmpty();
        assertThat(identityCalls).isEmpty();
    }

    @Test
    void productsAndCategoriesGoOnlyToCatalog() throws Exception {
        String auth = "Bearer " + token(60_000);
        mockMvc.perform(get("/api/products").queryParam("name", "milk").header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(content().string("catalog"));
        mockMvc.perform(get("/api/categories/c-1").header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(content().string("catalog"));
        assertThat(catalogCalls).containsExactly("GET /api/products?name=milk " + auth, "GET /api/categories/c-1 " + auth);
        assertThat(purchasingCalls).isEmpty();
    }

    @Test
    void connectionLostReturnsServiceUnavailable() throws Exception {
        mockMvc.perform(get("/api/products/disconnect").header("Authorization", "Bearer " + token(60_000)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value("Downstream service is unavailable"))
                .andExpect(jsonPath("$.path").value("/api/products/disconnect"));
        mockMvc.perform(get("/api/products/disconnect").header("Authorization", "Bearer " + token(60_000)).header("Accept-Language", "vi"))
                .andExpect(jsonPath("$.message").value("Dịch vụ phía sau hiện không phản hồi"));
    }

    @Test
    void warehouseAndStockRoutesGoOnlyToInventory() throws Exception {
        String auth = "Bearer " + token(60_000);
        for (String route : List.of("warehouses", "inventory", "inventory-lots", "stock-movements", "reports/daily-inbound")) {
            mockMvc.perform(get("/api/" + route).header("Authorization", auth))
                    .andExpect(status().isOk()).andExpect(content().string("inventory"));
        }
        mockMvc.perform(post("/internal/receipts").header("Authorization", auth)).andExpect(status().isNotFound());
        assertThat(inventoryCalls).hasSize(5);
        assertThat(purchasingCalls).isEmpty();
    }

    private static String token(long validForMillis) {
        return Jwts.builder().subject("admin").claim("role", "ADMIN").claim("uid", "user-1")
                .expiration(new Date(System.currentTimeMillis() + validForMillis))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET))).compact();
    }

    // Answers 200 with its name and records "METHOD path[?query][ Authorization]"
    private static HttpServer fakeService(String name, List<String> calls) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                if (exchange.getRequestURI().getPath().endsWith("/disconnect")) {
                    exchange.close();
                    return;
                }
                String query = exchange.getRequestURI().getRawQuery();
                String auth = exchange.getRequestHeaders().getFirst("Authorization");
                calls.add(exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath()
                        + (query != null ? "?" + query : "") + (auth != null && !name.equals("identity") ? " " + auth : ""));
                exchange.getRequestBody().readAllBytes();
                byte[] body = name.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
