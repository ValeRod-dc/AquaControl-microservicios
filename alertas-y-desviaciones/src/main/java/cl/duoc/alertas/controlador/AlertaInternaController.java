package cl.duoc.alertas.controlador;

import cl.duoc.alertas.dto.AlertaResponse;
import cl.duoc.alertas.dto.CrearAlertaRequest;
import cl.duoc.alertas.servicio.AlertaService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/internal/v1/alertas")
public class AlertaInternaController {
    private final AlertaService alertas;
    private final String apiKey;

    public AlertaInternaController(
            AlertaService alertas,
            @Value("${alertas.api-key}") String apiKey) {
        this.alertas = alertas;
        this.apiKey = apiKey;
    }

    @PostMapping("/desviaciones")
    @ResponseStatus(HttpStatus.CREATED)
    public AlertaResponse crearDesdeMedicion(
            @Parameter(description = "Clave interna configurada mediante ALERTAS_API_KEY; no la compartas",
                    example = "clave-interna-configurada")
            @RequestHeader("X-Internal-Api-Key") String clave,
            @Valid @RequestBody CrearAlertaRequest solicitud) {
        if (!apiKey.equals(clave)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Clave interna inválida");
        }
        return alertas.crearDesdeMedicion(solicitud);
    }
}
