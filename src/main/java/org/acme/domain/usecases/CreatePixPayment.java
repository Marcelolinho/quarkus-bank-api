package org.acme.domain.usecases;

import org.acme.domain.dto.request.PixKeyRequestDTO;
import org.acme.domain.dto.request.PixPaymentRequestDTO;
import org.acme.domain.dto.response.PixPaymentResponseDTO;
import org.acme.domain.exception.ApiException;
import org.acme.domain.mapper.PixPaymentMapper;
import org.acme.infra.panache.models.PanachePixPayment;
import org.acme.presentation.client.celcoin.CelcoinClient;
import org.acme.presentation.client.celcoin.dto.response.CelcoinPixKeyResponseDTO;
import org.acme.presentation.client.celcoin.dto.response.CelcoinPixPaymentResponseDTO;
import org.acme.presentation.client.celcoin.services.CelcoinAuthenticationService;
import org.acme.presentation.client.celcoin.services.CelcoinCheckPixKeyService;
import org.acme.presentation.client.celcoin.services.CelcoinPixPaymentService;

import java.util.UUID;

public class CreatePixPayment {

    CelcoinClient celcoinClient;

    CelcoinAuthenticationService authService;

    public CreatePixPayment(CelcoinClient celcoinClient, CelcoinAuthenticationService authService) {
        this.celcoinClient = celcoinClient;
        this.authService = authService;
    }

    public PixPaymentResponseDTO pay(PixPaymentRequestDTO dto) {
        validate(dto);

        CelcoinPixKeyResponseDTO pixKey = new CelcoinCheckPixKeyService(authService, celcoinClient)
                .checkPixKey(dto.debitParty().account(), toPixKeyRequest(dto.key()));

        UUID id = UUID.randomUUID();
        CelcoinPixPaymentResponseDTO response = new CelcoinPixPaymentService(authService, celcoinClient)
                .pay(PixPaymentMapper.toCelcoinRequestDTO(dto, pixKey, id.toString()));

        PanachePixPayment entity = PixPaymentMapper.toEntity(id, dto, response);
        entity.persist();
        return PixPaymentMapper.toResponseDTO(entity);
    }

    public PixPaymentResponseDTO simulate(PixPaymentRequestDTO dto) {
        validate(dto);

        UUID id = UUID.randomUUID();
        CelcoinPixPaymentResponseDTO simulated = new CelcoinPixPaymentResponseDTO(null, "SIMULATED", null, null, null);

        PanachePixPayment entity = PixPaymentMapper.toEntity(id, dto, simulated);
        entity.persist();
        return PixPaymentMapper.toResponseDTO(entity);
    }

    private static PixKeyRequestDTO toPixKeyRequest(String key) {
        PixKeyRequestDTO request = new PixKeyRequestDTO();
        request.setKey(key);
        return request;
    }

    static void validate(PixPaymentRequestDTO dto) {
        if (dto == null || dto.key() == null || dto.key().isBlank()) {
            throw new ApiException(400, "key is required");
        }
        if (dto.amount() == null || dto.amount().signum() <= 0) {
            throw new ApiException(400, "amount must be greater than zero");
        }
        if (dto.amount().stripTrailingZeros().scale() > 2) {
            throw new ApiException(400, "amount must have at most 2 decimal places");
        }
        if (dto.debitParty() == null || dto.debitParty().account() == null || dto.debitParty().account().isBlank()) {
            throw new ApiException(400, "debitParty.account is required");
        }
    }
}
