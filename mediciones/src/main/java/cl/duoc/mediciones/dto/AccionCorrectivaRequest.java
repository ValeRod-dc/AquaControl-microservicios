package cl.duoc.mediciones.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AccionCorrectivaRequest(
        @Schema(example = "Se limpió el dosificador y se ajustó la dosificación")
        @NotBlank @Size(max = 4000) String descripcion) {
}
