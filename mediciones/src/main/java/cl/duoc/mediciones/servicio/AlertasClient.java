package cl.duoc.mediciones.servicio;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import cl.duoc.mediciones.dto.AlertaCatalogoResponse;
import cl.duoc.mediciones.dto.CrearAlertaRequest;
import cl.duoc.mediciones.error.ServicioDependenciaException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class AlertasClient {
    private final RestClient alertas;
    private final String apiKey;

    public AlertasClient(
            @Qualifier("alertasRestClient") RestClient alertas,
            @Value("${alertas.api-key}") String apiKey) {
        this.alertas = alertas;
        this.apiKey = apiKey;
    }

    public void registrar(CrearAlertaRequest solicitud) {
        try {
            AlertaCatalogoResponse respuesta = alertas.post()
                    .uri("/api/internal/v1/alertas/desviaciones")
                    .header("X-Internal-Api-Key", apiKey)
                    .body(solicitud)
                    .retrieve()
                    .body(AlertaCatalogoResponse.class);
            if (respuesta == null) {
                throw new ServicioDependenciaException(
                        "alertas-y-desviaciones respondió sin confirmar la alerta", null);
            }
        } catch (RestClientException ex) {
            throw new ServicioDependenciaException(
                    "No fue posible registrar la alerta en alertas-y-desviaciones", ex);
        }
    }

    public List<AlertaCatalogoResponse> listar(
            Jwt jwt,
            Long granjaId,
            Long puntoId,
            LocalDateTime fechaDesde,
            LocalDateTime fechaHasta) {
        try {
            AlertaCatalogoResponse[] respuesta = alertas.get()
                    .uri(uriBuilder -> {
                        uriBuilder.path("/api/v1/alertas");
                        if (granjaId != null) uriBuilder.queryParam("granjaId", granjaId);
                        if (puntoId != null) uriBuilder.queryParam("puntoId", puntoId);
                        if (fechaDesde != null) uriBuilder.queryParam("fechaDesde", fechaDesde);
                        if (fechaHasta != null) uriBuilder.queryParam("fechaHasta", fechaHasta);
                        return uriBuilder.build();
                    })
                    .header("Authorization", "Bearer " + jwt.getTokenValue())
                    .retrieve()
                    .body(AlertaCatalogoResponse[].class);
            if (respuesta == null) {
                throw new ServicioDependenciaException(
                        "alertas-y-desviaciones respondió sin el listado de alertas", null);
            }
            return Arrays.asList(respuesta);
        } catch (RestClientException ex) {
            throw new ServicioDependenciaException(
                    "No fue posible consultar alertas-y-desviaciones", ex);
        }
    }
}
