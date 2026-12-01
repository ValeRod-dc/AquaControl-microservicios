package cl.duoc.granjaspuntos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PuntoMedicionRequest(

        @NotNull(message = "el id de la granja es obligatorio")
        @Positive(message = "el id de la granja debe ser positivo")
        Long granjaId,

        @NotBlank(message = "el código es obligatorio")
        @Size(max = 30, message = "el código no puede superar 30 caracteres")
        @Pattern(regexp = "[A-Za-z0-9-]+", message = "el código solo puede contener letras, números y guiones")
        String codigo,

        @NotBlank(message = "el nombre es obligatorio")
        @Size(max = 120, message = "el nombre no puede superar 120 caracteres")
        String nombre,

        @NotBlank(message = "el galpón es obligatorio")
        @Size(max = 80, message = "el galpón no puede superar 80 caracteres")
        String galpon,

        @NotBlank(message = "el tipo es obligatorio")
        @Size(max = 40, message = "el tipo no puede superar 40 caracteres")
        String tipo) {
}
