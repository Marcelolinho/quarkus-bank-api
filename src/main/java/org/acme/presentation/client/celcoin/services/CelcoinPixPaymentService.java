package org.acme.presentation.client.celcoin.services;

import org.acme.presentation.client.celcoin.CelcoinClient;
import org.acme.presentation.client.celcoin.dto.request.CelcoinPixPaymentRequestDTO;
import org.acme.presentation.client.celcoin.dto.response.CelcoinPixPaymentResponseDTO;

public class CelcoinPixPaymentService {

    private CelcoinAuthenticationService authenticationService;
    private CelcoinClient celcoinClient;

    public CelcoinPixPaymentService(CelcoinAuthenticationService authenticationService, CelcoinClient celcoinClient) {
        this.authenticationService = authenticationService;
        this.celcoinClient = celcoinClient;
    }

    public CelcoinPixPaymentResponseDTO pay(CelcoinPixPaymentRequestDTO requestDTO) {
        return celcoinClient.pay(authenticationService.getToken(), requestDTO);
    }
}
