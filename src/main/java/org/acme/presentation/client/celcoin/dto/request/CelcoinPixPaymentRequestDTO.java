package org.acme.presentation.client.celcoin.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CelcoinPixPaymentRequestDTO(
        BigDecimal amount,
        String clientCode,
        String endToEndId,
        String initiationType,
        String paymentType,
        String urgency,
        String transactionType,
        CelcoinPixPaymentParty debitParty,
        CelcoinPixPaymentParty creditParty,
        String remittanceInformation
) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CelcoinPixPaymentParty(
            String account,
            String bank,
            String branch,
            String personType,
            String taxId,
            String accountType,
            String name,
            String key
    ) {
    }
}
