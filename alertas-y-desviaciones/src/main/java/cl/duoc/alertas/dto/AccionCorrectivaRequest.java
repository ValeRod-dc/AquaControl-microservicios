package cl.duoc.alertas.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record AccionCorrectivaRequest(
        @Schema(description = "Medida realizada para corregir la desviación", example =
                "Se ajustó el dosificador de cloro y se tomó una medición de verificación.")
        @NotBlank @Size(max = 4000) String descripcion) {
}
