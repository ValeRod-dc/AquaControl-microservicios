package cl.duoc.alertas.servicio;

import cl.duoc.alertas.dto.MedicionResumen;
import cl.duoc.alertas.error.RecursoNoEncontradoException;
import cl.duoc.alertas.error.ServicioDependenciaException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class MedicionesClient {
    private final RestClient mediciones;

    public MedicionesClient(@Qualifier("medicionesRestClient") RestClient mediciones) {
        this.mediciones = mediciones;
    }

    public MedicionResumen obtener(Long id, Jwt jwt) {
        try {
            MedicionResumen medicion = mediciones.get()
                    .uri("/api/v1/mediciones/{id}", id)
                    .header("Authorization", "Bearer " + jwt.getTokenValue())
                    .retrieve()
                    .body(MedicionResumen.class);
            if (medicion == null) {
                throw new ServicioDependenciaException(
                        "mediciones respondió sin datos para la verificación", null);
            }
            return medicion;
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new RecursoNoEncontradoException("Medición no encontrada");
            }
            throw new ServicioDependenciaException(
                    "mediciones rechazó la consulta de verificación", ex);
        } catch (RestClientException ex) {
            throw new ServicioDependenciaException(
                    "No fue posible consultar mediciones para verificar la alerta", ex);
        }
    }
}
