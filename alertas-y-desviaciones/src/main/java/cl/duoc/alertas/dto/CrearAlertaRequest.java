package cl.duoc.alertas.dto;

import java.time.LocalDateTime;

import cl.duoc.alertas.modelo.EstadoMedicion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record CrearAlertaRequest(
        @Schema(description = "Identificador de la medición que generó la desviación", example = "42")
        @NotNull @Positive Long medicionId,
        @Schema(description = "Identificador del punto donde se tomó la medición", example = "1")
        @NotNull @Positive Long puntoId,
        @Schema(description = "Identificador del usuario que registró la medición", example = "12")
        @NotNull @PositiveOrZero Long registradaPorUserId,
        @Schema(description = "Severidad calculada para la medición", example = "ADVERTENCIA",
                allowableValues = {"NORMAL", "ADVERTENCIA", "CRITICO"})
        @NotNull EstadoMedicion severidad,
        @Schema(description = "Tipo de desviación detectada", example = "CLORO_INSUFICIENTE")
        @NotBlank @Size(max = 32) String tipo,
        @Schema(description = "Fecha y hora local de la medición", example = "2026-11-30T10:30:00",
                format = "date-time")
        @NotNull LocalDateTime fechaHora) {
}
