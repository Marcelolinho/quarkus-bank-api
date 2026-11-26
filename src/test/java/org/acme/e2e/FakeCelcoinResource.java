package org.acme.e2e;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class FakeCelcoinResource implements QuarkusTestResourceLifecycleManager {

    static final int LATENCY_MS = 100;
    static final AtomicInteger TOKEN_CALLS = new AtomicInteger();
    static final AtomicInteger KEY_LOOKUP_CALLS = new AtomicInteger();
    static final AtomicInteger PAYMENT_CALLS = new AtomicInteger();

    private static final String TOKEN_JSON = """
            {"access_token":"fake-token","token_type":"bearer","expires_in":3600}
            """;

    private static final String PIX_KEY_JSON = """
            {
              "status": "SUCCESS",
              "body": {
                "keyType": "EMAIL",
                "key": "testepix@celcoin.com.br",
                "account": {"participant": "30306294", "branch": "0", "account": "********", "accountType": "CACC", "createDate": null},
                "owner": {"type": "NATURAL_PERSON", "documentNumber": "***778477**", "name": "Fulano de Tal"},
                "endtoEndId": "E1393589320220720183401897103833",
                "creationDate": null,
                "keyOwnershipDate": null,
                "openClaimCreationDate": null,
                "statistics": null,
                "isSameTaxId": false
              },
              "version": "1.0.0"
            }
            """;

    private static final String PAYMENT_JSON = """
            {"transactionId": 123456, "code": "SUCCESS", "slip": "", "slipAuth": "", "endToEndId": "E1393589320220720183401897103833"}
            """;

    private HttpServer server;

    @Override
    public Map<String, String> start() {
        try {
            server = HttpServer.create(new InetSocketAddress("localhost", 0), 1000);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/v5/token", exchange -> respond(exchange, TOKEN_CALLS, TOKEN_JSON));
        server.createContext("/baas/v2/pix/dict/entry/external/", exchange -> respond(exchange, KEY_LOOKUP_CALLS, PIX_KEY_JSON));
        server.createContext("/pix/v1/payment", exchange -> respond(exchange, PAYMENT_CALLS, PAYMENT_JSON));
        server.start();

        return Map.of(
                "quarkus.rest-client.celcoin.url", "http://localhost:" + server.getAddress().getPort(),
                "celcoin.client.id", "fake-client-id",
                "celcoin.client.secret", "fake-client-secret"
        );
    }

    @Override
    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private static void respond(HttpExchange exchange, AtomicInteger counter, String json) throws IOException {
        counter.incrementAndGet();
        exchange.getRequestBody().readAllBytes();
        try {
            Thread.sleep(LATENCY_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }
}
