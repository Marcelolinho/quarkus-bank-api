package org.acme.domain.usecases;

import org.acme.domain.dto.request.PixPaymentRequestDTO;
import org.acme.domain.dto.request.PixPaymentRequestDTO.PixPaymentDebitParty;
import org.acme.domain.exception.ApiException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CreatePixPaymentTest {

    private static final PixPaymentDebitParty DEBIT = new PixPaymentDebitParty("3794245", "30", "13935893000109", "CACC", "IS2B");

    @Test
    void acceptsValidPayment() {
        assertDoesNotThrow(() -> CreatePixPayment.validate(payment("testepix@celcoin.com.br", "2.50", DEBIT)));
        assertDoesNotThrow(() -> CreatePixPayment.validate(payment("testepix@celcoin.com.br", "2.500", DEBIT)));
    }

    @Test
    void rejectsInvalidPayments() {
        assertBadRequest(null);
        assertBadRequest(payment(" ", "2", DEBIT));
        assertBadRequest(payment("testepix@celcoin.com.br", null, DEBIT));
        assertBadRequest(payment("testepix@celcoin.com.br", "0", DEBIT));
        assertBadRequest(payment("testepix@celcoin.com.br", "-1", DEBIT));
        assertBadRequest(payment("testepix@celcoin.com.br", "1.001", DEBIT));
        assertBadRequest(payment("testepix@celcoin.com.br", "2", null));
    }

    private static PixPaymentRequestDTO payment(String key, String amount, PixPaymentDebitParty debitParty) {
        return new PixPaymentRequestDTO(key, amount == null ? null : new BigDecimal(amount), null, debitParty);
    }

    private static void assertBadRequest(PixPaymentRequestDTO dto) {
        assertEquals(400, assertThrows(ApiException.class, () -> CreatePixPayment.validate(dto)).getCode());
    }
}
