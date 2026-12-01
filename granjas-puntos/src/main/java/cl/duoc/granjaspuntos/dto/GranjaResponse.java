package cl.duoc.granjaspuntos.dto;

import java.math.BigDecimal;

import cl.duoc.granjaspuntos.modelo.Granja;

public record GranjaResponse(
        Long id,
        String codigo,
        String nombre,
        String ubicacion,
        BigDecimal latitud,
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
