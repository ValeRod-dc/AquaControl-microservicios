package cl.duoc.mediciones.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

public record ReporteMedicionesResponse(
        @Schema(example = "2026-11-01T00:00:00") LocalDateTime fechaDesde,
        @Schema(example = "2026-11-30T23:59:59") LocalDateTime fechaHasta,
        Long granjaId,
        @Schema(example = "1") Long puntoId,
        @Schema(example = "120") long totalMediciones,
        @Schema(example = "4.15") BigDecimal promedioCloroLibre,
        BigDecimal minimoCloroLibre,
        BigDecimal maximoCloroLibre,
        @Schema(example = "7.20") BigDecimal promedioPh,
        @Schema(example = "18.50") BigDecimal promedioTemperatura,
        @Schema(example = "2.300") BigDecimal promedioTurbidez,
        Map<String, Long> medicionesPorEstado,
        List<ReportePuntoResponse> comparacionPorPunto,
        long alertasAbiertas,
        long alertasCerradas,
        long accionesCorrectivas) {
}
