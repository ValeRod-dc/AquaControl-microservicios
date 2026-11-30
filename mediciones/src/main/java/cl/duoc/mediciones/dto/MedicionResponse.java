package cl.duoc.mediciones.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

import cl.duoc.mediciones.modelo.EstadoMedicion;
import cl.duoc.mediciones.modelo.Medicion;
import io.swagger.v3.oas.annotations.media.Schema;

public record MedicionResponse(
        @Schema(description = "Identificador de la medición", example = "42")
        Long id,
        @Schema(description = "Identificador del punto de medición", example = "1")
        Long puntoId,
        @Schema(description = "ID del usuario tomado del JWT que registró la medición", example = "12")
        Long registradoPorUserId,
        @Schema(description = "Cloro libre en ppm", example = "4.20")
        BigDecimal cloroLibre,
        @Schema(description = "pH medido", example = "7.20")
        BigDecimal ph,
        @Schema(description = "Temperatura en °C", example = "18.50")
        BigDecimal temperatura,
        @Schema(description = "Turbidez en NTU", example = "2.300")
        BigDecimal turbidez,
        @Schema(description = "Fecha/hora local de la toma", example = "2026-11-30T10:30:00")
        LocalDateTime fechaHora,
        @Schema(description = "Estado calculado por el backend a partir del cloro",
                example = "NORMAL", allowableValues = {"NORMAL", "ADVERTENCIA", "CRITICO"})
        EstadoMedicion estado,
        @Schema(description = "Observaciones", example = "Muestra tomada en el bebedero A-1")
        String observaciones,
        @Schema(description = "URI o ruta de la evidencia", example = "content://evidencia/medicion-12.jpg")
        String evidenciaUri,
        @Schema(description = "Fecha de creación en el servidor (UTC)", example = "2026-11-30T13:30:00Z")
        Instant creadoEn) {

    public static MedicionResponse desde(Medicion medicion) {
        return new MedicionResponse(
                medicion.getId(),
                medicion.getPuntoId(),
                medicion.getRegistradoPorUserId(),
                medicion.getCloroLibre(),
                medicion.getPh(),
                medicion.getTemperatura(),
                medicion.getTurbidez(),
                medicion.getFechaHora(),
                medicion.getEstado(),
                medicion.getObservaciones(),
                medicion.getEvidenciaUri(),
                medicion.getCreadoEn());
    }
}
