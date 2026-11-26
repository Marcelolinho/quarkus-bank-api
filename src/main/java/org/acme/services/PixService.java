package org.acme.services;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import jakarta.transaction.Transactional;
import org.acme.domain.bo.StaticPixQRCodeBO;
import org.acme.domain.dto.request.PixKeyRequestDTO;
import org.acme.domain.dto.request.PixPaymentRequestDTO;
import org.acme.domain.dto.request.StaticPixQRCodeRequestDTO;
import org.acme.domain.dto.response.PixKeyResponseDTO;
import org.acme.domain.dto.response.PixPaymentResponseDTO;
import org.acme.domain.dto.response.StaticPixQRCodeResponseDTO;
import org.acme.domain.exception.ApiException;
import org.acme.domain.mapper.PixKeyMapper;
import org.acme.domain.mapper.StaticPixQRCodeMapper;
import org.acme.domain.usecases.CreatePixPayment;
import org.acme.domain.usecases.CreateStaticQRCode;
import org.acme.presentation.client.celcoin.CelcoinClient;
import org.acme.presentation.client.celcoin.dto.response.CelcoinPixKeyResponseDTO;
import org.acme.presentation.client.celcoin.services.CelcoinAuthenticationService;
import org.acme.presentation.client.celcoin.services.CelcoinCheckPixKeyService;

@ApplicationScoped
public class PixService {

    @Inject
    CelcoinAuthenticationService celcoinAuthentication;

    @Inject
    @RestClient
    CelcoinClient celcoinClient;

    @ConfigProperty(name = "pix.simulation.enabled", defaultValue = "false")
    boolean simulationEnabled;

    @Transactional
    public StaticPixQRCodeResponseDTO createQRCodeByKey(StaticPixQRCodeRequestDTO dto) {
        CreateStaticQRCode createStaticQRCodeUseCase = new CreateStaticQRCode(celcoinClient, celcoinAuthentication);

        StaticPixQRCodeBO response = createStaticQRCodeUseCase.createPixPayment(dto);

        return StaticPixQRCodeMapper.toResponseDTO(response);
    }

    public PixKeyResponseDTO consultPixKey(String account, PixKeyRequestDTO dto) {
        CelcoinPixKeyResponseDTO response = new CelcoinCheckPixKeyService(celcoinAuthentication, celcoinClient)
                .checkPixKey(account, dto);

        return PixKeyMapper.celcoinToResponseDTO(response);
    }

    @Transactional
    public PixPaymentResponseDTO pay(PixPaymentRequestDTO dto) {
        return new CreatePixPayment(celcoinClient, celcoinAuthentication).pay(dto);
    }

    @Transactional
    public PixPaymentResponseDTO simulatePayment(PixPaymentRequestDTO dto) {
        if (!simulationEnabled) {
            throw new ApiException(404, "Not Found");
        }
        return new CreatePixPayment(celcoinClient, celcoinAuthentication).simulate(dto);
    }
}
