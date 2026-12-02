package cl.duoc.mediciones.dto;

import cl.duoc.mediciones.modelo.PuntoMedicion;
import io.swagger.v3.oas.annotations.media.Schema;

public record PuntoMedicionResponse(
        @Schema(description = "Identificador del punto de medición", example = "1")
        Long id,
        @Schema(description = "Identificador de la granja", example = "1")
        Long granjaId,
        @Schema(description = "Nombre de la granja", example = "Granja El Roble")
        String granja,
        @Schema(description = "Código único del punto", example = "A-1")
        String codigo,
        @Schema(description = "Galpón donde está ubicado el punto", example = "Galpón A")
        String galpon,
        @Schema(description = "Nombre o ubicación del punto de medición", example = "Bebedero Galpón A-1")
        String ubicacion,
        @Schema(description = "Tipo de punto de medición", example = "BEBEDERO",
                allowableValues = {"BEBEDERO", "ESTANQUE", "DISTRIBUCION"})
        String tipo) {

    public static PuntoMedicionResponse desde(PuntoMedicion punto) {
        return new PuntoMedicionResponse(
                punto.getId(),
                punto.getGranja().getId(),
                punto.getGranja().getNombre(),
                punto.getCodigo(),
                punto.getGalpon(),
                punto.getUbicacion(),
                punto.getTipo());
    }
}
