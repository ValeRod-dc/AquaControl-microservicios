package cl.duoc.usuariosacceso.servicio;

import java.util.Arrays;
import java.util.List;

import cl.duoc.usuariosacceso.dto.PuntoCatalogoResponse;
import cl.duoc.usuariosacceso.error.ServicioDependenciaException;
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

    public List<PuntoCatalogoResponse> listar(Jwt jwt) {
        try {
            PuntoCatalogoResponse[] puntos = granjasPuntos.get()
                    .uri("/api/v1/puntos")
                    .header("Authorization", "Bearer " + jwt.getTokenValue())
                    .retrieve()
                    .body(PuntoCatalogoResponse[].class);
            if (puntos == null) {
                throw new ServicioDependenciaException(
                        "granjas-puntos respondió sin el catálogo de puntos", null);
            }
            return Arrays.asList(puntos);
        } catch (RestClientException ex) {
            throw new ServicioDependenciaException(
                    "No fue posible consultar el catálogo de granjas y puntos", ex);
        }
    }
}
