package cl.duoc.mediciones.dto;

import java.math.BigDecimal;

public record GranjaCatalogoResponse(
        Long id,
        String codigo,
        String nombre,
        String ubicacion,
        BigDecimal latitud,
        BigDecimal longitud) {
}
