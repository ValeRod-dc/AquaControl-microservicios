package cl.duoc.mediciones.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ActualizarMedicionRequest(
        @Schema(description = "Cloro libre medido, en ppm", example = "4.20")
        @NotNull @DecimalMin(value = "3.00", message = "La corrección debe quedar entre 3.00 y 5.00 ppm")
        @DecimalMax(value = "5.00", message = "La corrección debe quedar entre 3.00 y 5.00 ppm")
        @Digits(integer = 5, fraction = 2)
        BigDecimal cloroLibre,
        @Schema(description = "pH del agua")
        @NotNull @DecimalMin("0.00") @DecimalMax("14.00") @Digits(integer = 3, fraction = 2)
        BigDecimal ph,
        @Schema(description = "Temperatura opcional en °C")
        @DecimalMin("-50.00") @DecimalMax("100.00") @Digits(integer = 4, fraction = 2)
        BigDecimal temperatura,
        @Schema(description = "Turbidez opcional en NTU")
        @DecimalMin("0.000") @DecimalMax("10000.000") @Digits(integer = 5, fraction = 3)
        BigDecimal turbidez,
        @Schema(description = "Observaciones de la medición")
        @Size(max = 65535) String observaciones) {
}
