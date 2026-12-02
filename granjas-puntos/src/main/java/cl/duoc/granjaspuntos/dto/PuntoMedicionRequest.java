package cl.duoc.granjaspuntos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record PuntoMedicionRequest(

        @Schema(description = "Identificador de la granja a la que pertenece el punto", example = "1")
        @NotNull(message = "el id de la granja es obligatorio")
        @Positive(message = "el id de la granja debe ser positivo")
        Long granjaId,

        @Schema(description = "Código único del punto de medición", example = "A-1")
        @NotBlank(message = "el código es obligatorio")
        @Size(max = 30, message = "el código no puede superar 30 caracteres")
        @Pattern(regexp = "[A-Za-z0-9-]+", message = "el código solo puede contener letras, números y guiones")
        String codigo,

        @Schema(description = "Nombre del punto de medición", example = "Bebedero Galpón A-1")
        @NotBlank(message = "el nombre es obligatorio")
        @Size(max = 120, message = "el nombre no puede superar 120 caracteres")
        String nombre,

        @Schema(description = "Galpón donde está ubicado el punto", example = "Galpón A")
        @NotBlank(message = "el galpón es obligatorio")
        @Size(max = 80, message = "el galpón no puede superar 80 caracteres")
        String galpon,

        @Schema(description = "Tipo de punto de medición", example = "BEBEDERO",
                allowableValues = {"BEBEDERO", "ESTANQUE", "DISTRIBUCION"})
        @NotBlank(message = "el tipo es obligatorio")
        @Size(max = 40, message = "el tipo no puede superar 40 caracteres")
        String tipo) {
}
