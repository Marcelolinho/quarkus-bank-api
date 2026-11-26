package org.acme.domain.dto.response;

import org.acme.domain.enums.PixTransactionStatusEnum;

import java.math.BigDecimal;
import java.util.UUID;

public record PixPaymentResponseDTO(
        UUID uuid,
        String key,
        BigDecimal amount,
        Long transactionId,
        String endToEndId,
        PixTransactionStatusEnum status
) {
}
