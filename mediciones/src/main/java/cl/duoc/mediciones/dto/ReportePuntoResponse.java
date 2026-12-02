package cl.duoc.mediciones.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;

public record ReportePuntoResponse(
        @Schema(description = "Identificador del punto de medición", example = "1")
        Long puntoId,
        @Schema(description = "Código del punto de medición", example = "A-1")
        String codigoPunto,
        @Schema(description = "Identificador de la granja", example = "1")
        Long granjaId,
        @Schema(description = "Nombre de la granja", example = "Granja El Roble")
        String granja,
        @Schema(description = "Cantidad de mediciones del punto", example = "25")
        long totalMediciones,
        @Schema(description = "Promedio de cloro libre en ppm", example = "4.20")
        BigDecimal promedioCloroLibre,
        @Schema(description = "Valor mínimo de cloro libre en ppm", example = "3.20")
        BigDecimal minimoCloroLibre,
        @Schema(description = "Valor máximo de cloro libre en ppm", example = "5.00")
        BigDecimal maximoCloroLibre) {
}
