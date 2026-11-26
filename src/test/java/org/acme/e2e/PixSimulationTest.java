package org.acme.e2e;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import org.acme.infra.panache.models.PanachePixPayment;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
@QuarkusTestResource(FakeCelcoinResource.class)
class PixSimulationTest {

    private static final String PAYMENT_JSON = """
            {
              "key": "testepix@celcoin.com.br",
              "amount": 2.50,
              "remittanceInformation": "simulation",
              "debitParty": {"account": "3794245", "branch": "30", "taxId": "13935893000109", "accountType": "CACC", "name": "IS2B"}
            }
            """;

    @Test
    void savesPaymentWithoutCallingCelcoin() {
        int celcoinCallsBefore = celcoinCalls();

        String id = given()
                .contentType("application/json")
                .body(PAYMENT_JSON)
                .when().post("/pix/pay/simulate")
                .then()
                .statusCode(200)
                .body("key", equalTo("testepix@celcoin.com.br"))
                .body("status", equalTo("PROCESSING"))
                .extract().path("uuid");

        PanachePixPayment saved = QuarkusTransaction.requiringNew().call(() -> PanachePixPayment.findById(UUID.fromString(id)));
        assertEquals("SIMULATED", saved.celcoinCode);
        assertEquals("3794245", saved.debitAccount);
        assertEquals(celcoinCallsBefore, celcoinCalls());
    }

    @Test
    void rejectsInvalidPayment() {
        given()
                .contentType("application/json")
                .body("{\"key\": \"testepix@celcoin.com.br\", \"amount\": 0}")
                .when().post("/pix/pay/simulate")
                .then()
                .statusCode(400)
                .body("code", equalTo(400))
                .body("reason", equalTo("amount must be greater than zero"));
    }

    private static int celcoinCalls() {
        return FakeCelcoinResource.TOKEN_CALLS.get()
                + FakeCelcoinResource.KEY_LOOKUP_CALLS.get()
                + FakeCelcoinResource.PAYMENT_CALLS.get();
    }
}
