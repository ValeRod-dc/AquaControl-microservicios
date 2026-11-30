package cl.duoc.mediciones.dto;

import java.math.BigDecimal;

public record ReportePuntoResponse(
        Long puntoId,
        String codigoPunto,
        Long granjaId,
        String granja,
        long totalMediciones,
        BigDecimal promedioCloroLibre,
        BigDecimal minimoCloroLibre,
        BigDecimal maximoCloroLibre) {
}
