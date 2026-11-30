package cl.duoc.mediciones.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CrearMedicionRequest(
        @Schema(description = "Identificador del punto del microservicio de Granjas y Puntos", example = "1")
        @NotNull @Positive Long puntoId,
        @Schema(description = "Cloro libre medido, en ppm", example = "4.20")
        @NotNull @DecimalMin("0.00") @DecimalMax("10.00") @Digits(integer = 5, fraction = 2)
        BigDecimal cloroLibre,
        @Schema(description = "pH del agua", example = "7.20")
        @NotNull @DecimalMin("0.00") @DecimalMax("14.00") @Digits(integer = 3, fraction = 2)
        BigDecimal ph,
        @Schema(description = "Temperatura del agua, en °C", example = "18.50")
        @NotNull @DecimalMin("-50.00") @DecimalMax("100.00") @Digits(integer = 4, fraction = 2)
        BigDecimal temperatura,
        @Schema(description = "Turbidez, en NTU", example = "2.300")
        @NotNull @DecimalMin("0.000") @DecimalMax("10000.000") @Digits(integer = 5, fraction = 3)
        BigDecimal turbidez,
        @Schema(description = "Fecha/hora local de la toma (ISO-8601); opcional para sincronización offline",
                example = "2026-11-30T10:30:00")
        @PastOrPresent LocalDateTime fechaHora,
        @Schema(description = "Observaciones de la medición", example = "Muestra tomada en el bebedero A-1")
        @Size(max = 65535) String observaciones,
        @Schema(description = "URI o ruta de la evidencia fotográfica", example = "content://evidencia/medicion-12.jpg")
        @Size(max = 2048) String evidenciaUri,
        @Schema(description = "Identificador único de la solicitud para reintentos seguros", example = "d2719b4e-79f8-4a56-9b1d-7dc7bf62e123")
        @Pattern(regexp = "[0-9a-fA-F-]{36}") String clientRequestId) {
}
