package com.modaexpress.resenas.integration;

import com.modaexpress.resenas.dto.BoletaExternaDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
public class VentasClientHttp {

    private final RestClient restClient;

    public VentasClientHttp(@Value("${gateway.url}") String gatewayUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(gatewayUrl)
                .build();
    }

    public BoletaExternaDto obtenerBoleta(Long boletaId, String authorizationHeader) {
        try {
            return restClient.get()
                    .uri("/ventas/{id}", boletaId)
                    .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                    .retrieve()
                    .body(BoletaExternaDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La boleta #" + boletaId + " no existe.");
        } catch (HttpClientErrorException.Forbidden | HttpClientErrorException.Unauthorized e) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para consultar la boleta #" + boletaId);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se pudo validar la compra con el servicio de ventas.");
        }
    }
}