package cl.duoc.mediciones.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AccionCorrectivaCatalogoResponse(
        Long id,
        Long medicionId,
        Long responsableUserId,
        String descripcion,
        LocalDateTime registradaEn) {
}
