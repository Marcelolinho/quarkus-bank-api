package org.acme.domain.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.acme.domain.dto.request.PixPaymentRequestDTO;
import org.acme.domain.dto.request.PixPaymentRequestDTO.PixPaymentDebitParty;
import org.acme.presentation.client.celcoin.dto.response.CelcoinPixKeyResponseDTO;
import org.acme.presentation.client.celcoin.dto.response.CelcoinPixKeyResponseDTO.CelcoinPixKeyAccount;
import org.acme.presentation.client.celcoin.dto.response.CelcoinPixKeyResponseDTO.CelcoinPixKeyOwner;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PixPaymentMapperTest {

    @Test
    void buildsDictTransferFromKeyLookup() throws Exception {
        PixPaymentRequestDTO dto = new PixPaymentRequestDTO(
                "testepix@celcoin.com.br",
                new BigDecimal("2.50"),
                "Texto de mensagem",
                new PixPaymentDebitParty("3794245", "30", "13935893000109", "CACC", "IS2B")
        );
        CelcoinPixKeyResponseDTO pixKey = new CelcoinPixKeyResponseDTO(
                "EMAIL",
                "testepix@celcoin.com.br",
                new CelcoinPixKeyAccount("30306294", "0", "********", "CACC", null),
                new CelcoinPixKeyOwner("NATURAL_PERSON", "***778477**", "Fulano de Tal"),
                "E1393589320220720183401897103833",
                null, null, null, null, false
        );

        JsonNode json = new ObjectMapper().valueToTree(PixPaymentMapper.toCelcoinRequestDTO(dto, pixKey, "client-code-1"));

        assertEquals(2.50, json.get("amount").asDouble());
        assertEquals("client-code-1", json.get("clientCode").asText());
        assertEquals("E1393589320220720183401897103833", json.get("endToEndId").asText());
        assertEquals("DICT", json.get("initiationType").asText());
        assertEquals("IMMEDIATE", json.get("paymentType").asText());
        assertEquals("HIGH", json.get("urgency").asText());
        assertEquals("TRANSFER", json.get("transactionType").asText());
        assertEquals("3794245", json.at("/debitParty/account").asText());
        assertFalse(json.get("debitParty").has("key"));
        assertEquals("testepix@celcoin.com.br", json.at("/creditParty/key").asText());
        assertEquals("30306294", json.at("/creditParty/bank").asText());
        assertEquals("Fulano de Tal", json.at("/creditParty/name").asText());
        assertEquals("***778477**", json.at("/creditParty/taxId").asText());
    }
}
