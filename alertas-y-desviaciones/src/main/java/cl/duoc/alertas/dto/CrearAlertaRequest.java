package cl.duoc.alertas.dto;

import java.time.LocalDateTime;

import cl.duoc.alertas.modelo.EstadoMedicion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CrearAlertaRequest(
        @NotNull @Positive Long medicionId,
        @NotNull @Positive Long puntoId,
        @NotNull @PositiveOrZero Long registradaPorUserId,
        @NotNull EstadoMedicion severidad,
        @NotBlank @Size(max = 32) String tipo,
        @NotNull LocalDateTime fechaHora) {
}
