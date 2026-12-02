package cl.duoc.granjaspuntos.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record GranjaRequest(

        @Schema(description = "Código único de la granja", example = "G1")
        @NotBlank(message = "el código es obligatorio")
        @Size(max = 20, message = "el código no puede superar 20 caracteres")
        @Pattern(regexp = "[A-Za-z0-9-]+", message = "el código solo puede contener letras, números y guiones")
        String codigo,

        @Schema(description = "Nombre de la granja", example = "Granja El Roble")
        @NotBlank(message = "el nombre es obligatorio")
        @Size(max = 120, message = "el nombre no puede superar 120 caracteres")
        String nombre,

        @Schema(description = "Comuna o ubicación de la granja", example = "Melipilla")
        @NotBlank(message = "la ubicación es obligatoria")
        @Size(max = 120, message = "la ubicación no puede superar 120 caracteres")
        String ubicacion,

        @Schema(description = "Latitud geográfica", example = "-33.684300")
        @DecimalMin(value = "-90", message = "la latitud debe estar entre -90 y 90")
        @DecimalMax(value = "90", message = "la latitud debe estar entre -90 y 90")
        BigDecimal latitud,

        @Schema(description = "Longitud geográfica", example = "-71.216100")
        @DecimalMin(value = "-180", message = "la longitud debe estar entre -180 y 180")
        @DecimalMax(value = "180", message = "la longitud debe estar entre -180 y 180")
        BigDecimal longitud) {
}
