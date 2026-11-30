package cl.duoc.mediciones.controlador;

import java.time.LocalDateTime;
import java.util.List;

import cl.duoc.mediciones.dto.AccionCorrectivaRequest;
import cl.duoc.mediciones.dto.AlertaResponse;
import cl.duoc.mediciones.dto.CerrarAlertaRequest;
import cl.duoc.mediciones.modelo.EstadoAlerta;
import cl.duoc.mediciones.servicio.AlertaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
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
@SecurityRequirement(name = "bearerAuth")
public class AlertaController {

    private final AlertaService alertas;

    public AlertaController(AlertaService alertas) {
        this.alertas = alertas;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_OPERARIO', 'ROLE_SUPERVISOR')")
    @Operation(summary = "Consultar alertas de granjas o puntos asignados")
    public List<AlertaResponse> listar(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @Positive Long granjaId,
            @RequestParam(required = false) @Positive Long puntoId,
            @RequestParam(required = false) EstadoAlerta estado,
            @Parameter(example = "2026-11-01T00:00:00")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaDesde,
            @Parameter(example = "2026-11-30T23:59:59")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaHasta) {
        return alertas.listar(jwt, granjaId, puntoId, estado, fechaDesde, fechaHasta);
    }

    @PostMapping("/{id}/acciones")
    @PreAuthorize("hasAnyAuthority('ROLE_OPERARIO', 'ROLE_SUPERVISOR')")
    @Operation(summary = "Registrar una acción correctiva asociada a la medición de alerta")
    public AlertaResponse agregarAccion(
            @PathVariable @Positive Long id,
            @Valid @RequestBody AccionCorrectivaRequest solicitud,
            @AuthenticationPrincipal Jwt jwt) {
        return alertas.agregarAccion(id, solicitud, jwt);
    }

    @PostMapping("/{id}/cerrar")
    @PreAuthorize("hasAuthority('ROLE_SUPERVISOR')")
    @Operation(summary = "Cerrar una alerta con acción correctiva y medición normal posterior")
    public AlertaResponse cerrar(
            @PathVariable @Positive Long id,
            @Valid @RequestBody CerrarAlertaRequest solicitud,
            @AuthenticationPrincipal Jwt jwt) {
        return alertas.cerrar(id, solicitud, jwt);
    }
}
