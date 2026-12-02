package cl.duoc.alertas.dto;

import java.time.LocalDateTime;

import cl.duoc.alertas.modelo.AccionCorrectiva;
import io.swagger.v3.oas.annotations.media.Schema;

public record AccionCorrectivaResponse(
        @Schema(description = "Identificador de la acción correctiva", example = "7")
        Long id,
        @Schema(description = "Identificador de la medición asociada", example = "42")
        Long medicionId,
        @Schema(description = "Identificador del usuario responsable", example = "12")
        Long responsableUserId,
        @Schema(description = "Descripción de la medida correctiva", example =
                "Se ajustó el dosificador de cloro y se tomó una medición de verificación.")
        String descripcion,
        @Schema(description = "Fecha y hora en que se registró la acción", example = "2026-11-30T10:35:00")
        LocalDateTime registradaEn) {
    public static AccionCorrectivaResponse desde(AccionCorrectiva accion) {
        return new AccionCorrectivaResponse(
                accion.getId(), accion.getMedicionId(), accion.getResponsableUserId(),
                accion.getDescripcion(), accion.getRegistradaEn());
    }
}
