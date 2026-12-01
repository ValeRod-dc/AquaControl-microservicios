package cl.duoc.alertas.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CerrarAlertaRequest(
        @NotNull @Positive Long medicionVerificacionId) {
}
