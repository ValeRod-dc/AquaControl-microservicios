package cl.duoc.mediciones.dto;

import java.time.LocalDateTime;

import cl.duoc.mediciones.modelo.AccionCorrectiva;

public record AccionCorrectivaResponse(
        Long id,
        Long medicionId,
        Long responsableUserId,
        String descripcion,
        LocalDateTime registradaEn) {

    public static AccionCorrectivaResponse desde(AccionCorrectiva accion) {
        return new AccionCorrectivaResponse(
                accion.getId(),
                accion.getMedicionId(),
                accion.getResponsableUserId(),
                accion.getDescripcion(),
                accion.getRegistradaEn());
    }
}
