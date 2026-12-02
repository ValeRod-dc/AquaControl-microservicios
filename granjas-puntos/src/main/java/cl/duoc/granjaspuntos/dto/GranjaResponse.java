package cl.duoc.granjaspuntos.dto;

import java.math.BigDecimal;

import cl.duoc.granjaspuntos.modelo.Granja;
import io.swagger.v3.oas.annotations.media.Schema;

public record GranjaResponse(
        @Schema(description = "Identificador de la granja", example = "1")
        Long id,
        @Schema(description = "Código único de la granja", example = "G1")
        String codigo,
        @Schema(description = "Nombre de la granja", example = "Granja El Roble")
        String nombre,
        @Schema(description = "Comuna o ubicación de la granja", example = "Melipilla")
        String ubicacion,
        @Schema(description = "Latitud geográfica", example = "-33.684300")
        BigDecimal latitud,
        @Schema(description = "Longitud geográfica", example = "-71.216100")
        BigDecimal longitud) {

    public static GranjaResponse desde(Granja granja) {
        return new GranjaResponse(
                granja.getId(),
                granja.getCodigo(),
                granja.getNombre(),
                granja.getUbicacion(),
                granja.getLatitud(),
                granja.getLongitud());
    }
}
