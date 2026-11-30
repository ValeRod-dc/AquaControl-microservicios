package cl.duoc.mediciones.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CerrarAlertaRequest(
        @Schema(description = "ID de una medición posterior dentro del rango aceptable", example = "81")
        @NotNull @Positive Long medicionVerificacionId) {
}
