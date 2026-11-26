package org.acme.domain.mapper;

import org.acme.domain.dto.request.PixPaymentRequestDTO;
import org.acme.domain.dto.request.PixPaymentRequestDTO.PixPaymentDebitParty;
import org.acme.domain.dto.response.PixPaymentResponseDTO;
import org.acme.domain.enums.PixTransactionStatusEnum;
import org.acme.infra.panache.models.PanachePixPayment;
import org.acme.presentation.client.celcoin.dto.request.CelcoinPixPaymentRequestDTO;
import org.acme.presentation.client.celcoin.dto.request.CelcoinPixPaymentRequestDTO.CelcoinPixPaymentParty;
import org.acme.presentation.client.celcoin.dto.response.CelcoinPixKeyResponseDTO;
import org.acme.presentation.client.celcoin.dto.response.CelcoinPixKeyResponseDTO.CelcoinPixKeyAccount;
import org.acme.presentation.client.celcoin.dto.response.CelcoinPixKeyResponseDTO.CelcoinPixKeyOwner;
import org.acme.presentation.client.celcoin.dto.response.CelcoinPixPaymentResponseDTO;

import java.util.UUID;

public class PixPaymentMapper {

    public static CelcoinPixPaymentRequestDTO toCelcoinRequestDTO(PixPaymentRequestDTO dto, CelcoinPixKeyResponseDTO pixKey, String clientCode) {
        return new CelcoinPixPaymentRequestDTO(
                dto.amount(),
                clientCode,
                pixKey.endToEndId(),
                "DICT",
                "IMMEDIATE",
                "HIGH",
                "TRANSFER",
                toCelcoinDebitParty(dto.debitParty()),
                toCelcoinCreditParty(pixKey),
                dto.remittanceInformation()
        );
    }

    public static PanachePixPayment toEntity(UUID id, PixPaymentRequestDTO dto, CelcoinPixPaymentResponseDTO response) {
        PanachePixPayment entity = new PanachePixPayment();
        entity.id = id;
        entity.pixKey = dto.key();
        entity.amount = dto.amount();
        entity.debitAccount = dto.debitParty().account();
        entity.remittanceInformation = dto.remittanceInformation();
        entity.transactionId = response.transactionId();
        entity.endToEndId = response.endToEndId();
        entity.celcoinCode = response.code();
        entity.status = PixTransactionStatusEnum.PROCESSING;
        return entity;
    }

    public static PixPaymentResponseDTO toResponseDTO(PanachePixPayment entity) {
        return new PixPaymentResponseDTO(
                entity.id,
                entity.pixKey,
                entity.amount,
                entity.transactionId,
                entity.endToEndId,
                entity.status
        );
    }

    private static CelcoinPixPaymentParty toCelcoinDebitParty(PixPaymentDebitParty debitParty) {
        return new CelcoinPixPaymentParty(
                debitParty.account(),
                null,
                debitParty.branch(),
                null,
                debitParty.taxId(),
                debitParty.accountType(),
                debitParty.name(),
                null
        );
    }

    private static CelcoinPixPaymentParty toCelcoinCreditParty(CelcoinPixKeyResponseDTO pixKey) {
        CelcoinPixKeyAccount account = pixKey.account();
        CelcoinPixKeyOwner owner = pixKey.owner();
        return new CelcoinPixPaymentParty(
                account == null ? null : account.account(),
                account == null ? null : account.participant(),
                account == null ? null : account.branch(),
                owner == null ? null : owner.type(),
                owner == null ? null : owner.documentNumber(),
                account == null ? null : account.accountType(),
                owner == null ? null : owner.name(),
                pixKey.key()
        );
    }
}
