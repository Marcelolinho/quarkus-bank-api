package org.acme.presentation.client.celcoin.dto.response;

public record CelcoinPixPaymentResponseDTO(
        Long transactionId,
        String code,
        String slip,
        String slipAuth,
        String endToEndId
) {
}
