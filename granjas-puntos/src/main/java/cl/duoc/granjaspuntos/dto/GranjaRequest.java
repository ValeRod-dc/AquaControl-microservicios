package cl.duoc.granjaspuntos.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record GranjaRequest(

        @NotBlank(message = "el código es obligatorio")
        @Size(max = 20, message = "el código no puede superar 20 caracteres")
        @Pattern(regexp = "[A-Za-z0-9-]+", message = "el código solo puede contener letras, números y guiones")
        String codigo,

        @NotBlank(message = "el nombre es obligatorio")
        @Size(max = 120, message = "el nombre no puede superar 120 caracteres")
        String nombre,

        @NotBlank(message = "la ubicación es obligatoria")
        @Size(max = 120, message = "la ubicación no puede superar 120 caracteres")
        String ubicacion,

        @DecimalMin(value = "-90", message = "la latitud debe estar entre -90 y 90")
        @DecimalMax(value = "90", message = "la latitud debe estar entre -90 y 90")
        BigDecimal latitud,

        @DecimalMin(value = "-180", message = "la longitud debe estar entre -180 y 180")
        @DecimalMax(value = "180", message = "la longitud debe estar entre -180 y 180")
        BigDecimal longitud) {
}
