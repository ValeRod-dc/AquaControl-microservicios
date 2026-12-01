package cl.duoc.alertas.servicio;

import java.util.Arrays;
import java.util.List;

import cl.duoc.alertas.dto.PuntoMedicionResumen;
import cl.duoc.alertas.error.ServicioDependenciaException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class CatalogoPuntosClient {
    private final RestClient granjasPuntos;

    public CatalogoPuntosClient(@Qualifier("granjasPuntosRestClient") RestClient granjasPuntos) {
        this.granjasPuntos = granjasPuntos;
    }

    public List<PuntoMedicionResumen> listar(Jwt jwt) {
        try {
            PuntoMedicionResumen[] puntos = granjasPuntos.get()
                    .uri("/api/v1/puntos")
                    .header("Authorization", "Bearer " + jwt.getTokenValue())
                    .retrieve()
                    .body(PuntoMedicionResumen[].class);
            if (puntos == null) {
                throw new ServicioDependenciaException(
                        "granjas-puntos respondió sin el catálogo de puntos", null);
            }
            return Arrays.asList(puntos);
        } catch (RestClientException ex) {
            throw new ServicioDependenciaException(
                    "No fue posible consultar los puntos en granjas-puntos", ex);
        }
    }
}
