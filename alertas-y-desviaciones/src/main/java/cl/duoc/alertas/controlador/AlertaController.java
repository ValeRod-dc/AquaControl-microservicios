package cl.duoc.alertas.controlador;

import java.time.LocalDateTime;
import java.util.List;

import cl.duoc.alertas.dto.AccionCorrectivaRequest;
import cl.duoc.alertas.dto.AlertaResponse;
import cl.duoc.alertas.dto.CerrarAlertaRequest;
import cl.duoc.alertas.modelo.EstadoAlerta;
import cl.duoc.alertas.servicio.AlertaService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/alertas")
public class AlertaController {
    private final AlertaService alertas;

    public AlertaController(AlertaService alertas) {
        this.alertas = alertas;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_OPERARIO', 'ROLE_SUPERVISOR', 'ROLE_JEFATURA')")
    public List<AlertaResponse> listar(
            @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "Filtrar por identificador de granja", example = "1")
            @RequestParam(required = false) @Positive Long granjaId,
            @Parameter(description = "Filtrar por identificador de punto", example = "1")
            @RequestParam(required = false) @Positive Long puntoId,
            @Parameter(description = "Filtrar por estado de la alerta", example = "ABIERTA",
                    schema = @io.swagger.v3.oas.annotations.media.Schema(
                            allowableValues = {"ABIERTA", "EN_PROCESO", "CERRADA"}))
            @RequestParam(required = false) EstadoAlerta estado,
            @Parameter(description = "Filtrar desde esta fecha y hora local", example = "2026-11-01T00:00:00")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaDesde,
            @Parameter(description = "Filtrar hasta esta fecha y hora local", example = "2026-11-30T23:59:59")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaHasta) {
        return alertas.listar(jwt, granjaId, puntoId, estado, fechaDesde, fechaHasta);
    }

    @PostMapping("/{id}/acciones")
    @PreAuthorize("hasAnyAuthority('ROLE_OPERARIO', 'ROLE_SUPERVISOR')")
    public AlertaResponse agregarAccion(
            @Parameter(description = "Identificador de la alerta", example = "42")
            @PathVariable @Positive Long id,
            @Valid @RequestBody AccionCorrectivaRequest solicitud,
            @AuthenticationPrincipal Jwt jwt) {
        return alertas.agregarAccion(id, solicitud, jwt);
    }

    @PostMapping("/{id}/iniciar-revision")
    @PreAuthorize("hasAuthority('ROLE_SUPERVISOR')")
    public AlertaResponse iniciarRevision(
            @Parameter(description = "Identificador de la alerta", example = "42")
            @PathVariable @Positive Long id,
            @AuthenticationPrincipal Jwt jwt) {
        return alertas.iniciarRevision(id, jwt);
    }

    @PostMapping("/{id}/cerrar")
    @PreAuthorize("hasAuthority('ROLE_SUPERVISOR')")
    public AlertaResponse cerrar(
            @Parameter(description = "Identificador de la alerta", example = "42")
            @PathVariable @Positive Long id,
            @Valid @RequestBody CerrarAlertaRequest solicitud,
            @AuthenticationPrincipal Jwt jwt) {
        return alertas.cerrar(id, solicitud, jwt);
    }

}
