package cl.duoc.alertas.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import io.swagger.v3.oas.annotations.media.Schema;

public record CerrarAlertaRequest(
        @Schema(description = "Identificador de una medición posterior que confirma la corrección", example = "47")
        @NotNull @Positive Long medicionVerificacionId) {
}
