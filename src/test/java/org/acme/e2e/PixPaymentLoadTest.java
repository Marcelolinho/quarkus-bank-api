package org.acme.e2e;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import org.acme.infra.panache.models.PanachePixPayment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
@QuarkusTestResource(FakeCelcoinResource.class)
@EnabledIfSystemProperty(named = "load", matches = "true")
class PixPaymentLoadTest {

    private static final int REQUESTS_PER_SECOND = 1000;
    private static final int TOTAL_REQUESTS = 1000;
    private static final Duration P95_TARGET = Duration.ofMillis(500);

    private static final String PAYMENT_JSON = """
            {
              "key": "testepix@celcoin.com.br",
              "amount": 2.50,
              "remittanceInformation": "load test",
              "debitParty": {"account": "3794245", "branch": "30", "taxId": "13935893000109", "accountType": "CACC", "name": "IS2B"}
            }
            """;

    @TestHTTPResource("/pix/pay")
    URI payUri;

    record Result(int status, long latencyNanos) {
    }

    @Test
    void handlesOneThousandPaymentsPerSecond() {
        long rowsBefore = countPayments();
        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .executor(Executors.newVirtualThreadPerTaskExecutor())
                .build();

        long intervalNanos = 1_000_000_000L / REQUESTS_PER_SECOND;
        long start = System.nanoTime();
        List<CompletableFuture<Result>> futures = new ArrayList<>(TOTAL_REQUESTS);
        for (int i = 0; i < TOTAL_REQUESTS; i++) {
            LockSupport.parkNanos(start + i * intervalNanos - System.nanoTime());
            futures.add(send(client));
        }
        List<Result> results = futures.stream().map(CompletableFuture::join).toList();
        double elapsedSeconds = (System.nanoTime() - start) / 1e9;

        List<Long> latencies = results.stream().map(Result::latencyNanos).sorted().toList();
        Map<Integer, Long> statuses = results.stream().collect(Collectors.groupingBy(Result::status, Collectors.counting()));
        long ok = statuses.getOrDefault(200, 0L);
        Duration p95 = percentile(latencies, 95);

        System.out.printf("""

                ===== Pix payment load test =====
                sent:        %d requests at %d req/s
                finished in: %.2f s (%.0f req/s completed)
                statuses:    %s
                latency:     p50=%d ms  p95=%d ms  p99=%d ms  max=%d ms
                celcoin:     token=%d  keyLookup=%d  payment=%d calls
                =================================

                """,
                TOTAL_REQUESTS, REQUESTS_PER_SECOND,
                elapsedSeconds, TOTAL_REQUESTS / elapsedSeconds,
                statuses,
                percentile(latencies, 50).toMillis(), p95.toMillis(), percentile(latencies, 99).toMillis(), percentile(latencies, 100).toMillis(),
                FakeCelcoinResource.TOKEN_CALLS.get(), FakeCelcoinResource.KEY_LOOKUP_CALLS.get(), FakeCelcoinResource.PAYMENT_CALLS.get());

        assertEquals(TOTAL_REQUESTS, ok, "non-200 responses: " + statuses);
        assertEquals(TOTAL_REQUESTS, countPayments() - rowsBefore, "pix_payment rows created");
        assertTrue(p95.compareTo(P95_TARGET) <= 0, "p95 " + p95.toMillis() + " ms is above target " + P95_TARGET.toMillis() + " ms");
    }

    private CompletableFuture<Result> send(HttpClient client) {
        HttpRequest request = HttpRequest.newBuilder(payUri)
                .timeout(Duration.ofSeconds(120))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(PAYMENT_JSON))
                .build();
        long sentAt = System.nanoTime();
        Function<Integer, Result> toResult = status -> new Result(status, System.nanoTime() - sentAt);
        return client.sendAsync(request, HttpResponse.BodyHandlers.discarding())
                .thenApply(response -> toResult.apply(response.statusCode()))
                .exceptionally(error -> toResult.apply(-1));
    }

    private static long countPayments() {
        return QuarkusTransaction.requiringNew().call(() -> PanachePixPayment.count());
    }

    private static Duration percentile(List<Long> sortedNanos, int percentile) {
        int index = (int) Math.ceil(percentile / 100.0 * sortedNanos.size()) - 1;
        return Duration.ofNanos(sortedNanos.get(Math.max(index, 0)));
    }
}
