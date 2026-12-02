package cl.duoc.alertas.dto;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import cl.duoc.alertas.modelo.Alerta;
import cl.duoc.alertas.modelo.EstadoAlerta;
import cl.duoc.alertas.modelo.EstadoMedicion;
import io.swagger.v3.oas.annotations.media.Schema;

public record AlertaResponse(
        @Schema(description = "Identificador de la alerta", example = "42")
        Long id,
        @Schema(description = "Identificador de la medición que originó la alerta", example = "42")
        Long medicionId,
        @Schema(description = "Identificador del punto de medición", example = "1")
        Long puntoId,
        @Schema(description = "Identificador del usuario que registró la medición", example = "12")
        Long registradaPorUserId,
        @Schema(description = "Severidad calculada para la medición", example = "ADVERTENCIA",
                allowableValues = {"NORMAL", "ADVERTENCIA", "CRITICO"})
        EstadoMedicion severidad,
        @Schema(description = "Tipo de desviación detectada", example = "CLORO_INSUFICIENTE")
        String tipo,
        @Schema(description = "Estado actual de la alerta", example = "CERRADA",
                allowableValues = {"ABIERTA", "EN_PROCESO", "CERRADA"})
        EstadoAlerta estado,
        @Schema(description = "Fecha y hora local de la medición asociada", example = "2026-11-30T10:30:00")
        LocalDateTime fechaHora,
        @Schema(description = "Acciones correctivas registradas para la alerta")
        List<AccionCorrectivaResponse> acciones,
        @Schema(description = "Identificador del usuario que cerró la alerta", example = "15")
        Long cerradaPorUserId,
        @Schema(description = "Identificador de la medición usada para verificar la corrección", example = "47")
        Long medicionVerificacionId,
        @Schema(description = "Fecha y hora UTC en que se cerró la alerta",
                example = "2026-11-30T13:45:00Z", format = "date-time")
        Instant cerradaEn) {
    public static AlertaResponse desde(Alerta alerta, List<AccionCorrectivaResponse> acciones) {
        return new AlertaResponse(
                alerta.getId(), alerta.getMedicionId(), alerta.getPuntoId(),
                alerta.getRegistradaPorUserId(), alerta.getSeveridad(), alerta.getTipo(),
                alerta.getEstado(), alerta.getFechaHora(), acciones,
                alerta.getCerradaPorUserId(), alerta.getMedicionVerificacionId(),
                alerta.getCerradaEn());
    }
}
