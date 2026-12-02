package cl.duoc.mediciones.dto;

import cl.duoc.mediciones.modelo.Granja;
import io.swagger.v3.oas.annotations.media.Schema;

public record GranjaResponse(
        @Schema(description = "Identificador de la granja", example = "1")
        Long id,
        @Schema(description = "Código único de la granja", example = "G1")
        String codigo,
        @Schema(description = "Nombre de la granja", example = "Granja El Roble")
        String nombre) {

    public static GranjaResponse desde(Granja granja) {
        return new GranjaResponse(granja.getId(), granja.getCodigo(), granja.getNombre());
    }
}
