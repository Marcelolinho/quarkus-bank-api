package org.acme.domain.dto.request;

import java.math.BigDecimal;

public record PixPaymentRequestDTO(
        String key,
        BigDecimal amount,
        String remittanceInformation,
        PixPaymentDebitParty debitParty
) {

    public record PixPaymentDebitParty(
            String account,
            String branch,
            String taxId,
            String accountType,
            String name
    ) {
    }
}
