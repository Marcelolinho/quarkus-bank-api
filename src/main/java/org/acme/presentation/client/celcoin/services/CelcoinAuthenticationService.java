package org.acme.presentation.client.celcoin.services;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.acme.domain.exception.ApiException;
import org.acme.presentation.client.celcoin.CelcoinClient;
import org.acme.presentation.client.celcoin.dto.request.CelcoinAuthenticationRequestDTO;
import org.acme.presentation.client.celcoin.dto.response.CelcoinAuthenticationResponseDTO;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Date;

@ApplicationScoped
public class CelcoinAuthenticationService {

    private CelcoinAuthenticationResponseDTO celcoinAccess;

    @ConfigProperty(name = "celcoin.client.id")
    String celcoinClientId;

    @ConfigProperty(name = "celcoin.client.secret")
    String celcoinClientSecret;

    @Inject
    @RestClient
    CelcoinClient celcoinClient;

    public String getToken() {
        if (getCelcoinAccess() != null && celcoinAccess.getTokenExpirationDate().after(new Date())) {
            return celcoinAccess.getAccessToken();
        }

        CelcoinAuthenticationResponseDTO response = authenticate();
        response.setAccessToken(String.format("Bearer %s", response.getAccessToken()));
        setCelcoinAccess(response);
        return response.getAccessToken();
    }

    private CelcoinAuthenticationResponseDTO authenticate() {
        CelcoinAuthenticationRequestDTO requestBody = new CelcoinAuthenticationRequestDTO(celcoinClientId, "client_credentials", celcoinClientSecret);

        try {
            return celcoinClient.authenticate(requestBody);
        } catch(Exception e) {
            throw new ApiException(502, "Couldn't authenticate to Celcoin. Please open a ticket so we can fix this problem as fast as possible.");
        }
    }

    public CelcoinAuthenticationResponseDTO getCelcoinAccess() {
        return celcoinAccess;
    }

    public void setCelcoinAccess(CelcoinAuthenticationResponseDTO celcoinAccess) {
        this.celcoinAccess = celcoinAccess;
    }
}
