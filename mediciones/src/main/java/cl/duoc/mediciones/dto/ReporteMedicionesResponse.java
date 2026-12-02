package cl.duoc.mediciones.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

public record ReporteMedicionesResponse(
        @Schema(description = "Inicio del período del reporte", example = "2026-11-01T00:00:00")
        LocalDateTime fechaDesde,
        @Schema(description = "Fin del período del reporte", example = "2026-11-30T23:59:59")
        LocalDateTime fechaHasta,
        @Schema(description = "Identificador de la granja filtrada", example = "1")
        Long granjaId,
        @Schema(description = "Identificador del punto filtrado", example = "1")
        Long puntoId,
        @Schema(description = "Cantidad total de mediciones", example = "120")
        long totalMediciones,
        @Schema(description = "Promedio de cloro libre en ppm", example = "4.15")
        BigDecimal promedioCloroLibre,
        @Schema(description = "Valor mínimo de cloro libre en ppm", example = "2.10")
        BigDecimal minimoCloroLibre,
        @Schema(description = "Valor máximo de cloro libre en ppm", example = "5.80")
        BigDecimal maximoCloroLibre,
        @Schema(description = "Promedio de pH", example = "7.20")
        BigDecimal promedioPh,
        @Schema(description = "Promedio de temperatura del agua en °C", example = "18.50")
        BigDecimal promedioTemperatura,
        @Schema(description = "Promedio de turbidez en NTU", example = "2.300")
        BigDecimal promedioTurbidez,
        @Schema(description = "Cantidad de mediciones agrupadas por estado",
                example = "{\"NORMAL\": 100, \"ADVERTENCIA\": 15, \"CRITICO\": 5}")
        Map<String, Long> medicionesPorEstado,
        @Schema(description = "Comparación de resultados por punto")
        List<ReportePuntoResponse> comparacionPorPunto,
        @Schema(description = "Cantidad de alertas abiertas", example = "3")
        long alertasAbiertas,
        @Schema(description = "Cantidad de alertas cerradas", example = "8")
        long alertasCerradas,
        @Schema(description = "Cantidad de acciones correctivas registradas", example = "10")
        long accionesCorrectivas) {
}
