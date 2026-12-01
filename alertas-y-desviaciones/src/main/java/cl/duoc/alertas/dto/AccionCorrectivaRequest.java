package cl.duoc.alertas.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AccionCorrectivaRequest(
        @NotBlank @Size(max = 4000) String descripcion) {
}
