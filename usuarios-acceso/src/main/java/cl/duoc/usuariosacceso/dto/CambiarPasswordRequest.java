package cl.duoc.usuariosacceso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CambiarPasswordRequest(
        @Schema(description = "Contraseña actual del usuario", format = "password")
        @NotBlank String contrasenaActual,
        @Schema(description = "Nueva contraseña (entre 8 y 72 caracteres)", format = "password")
        @NotBlank @Size(min = 8, max = 72) String nuevaContrasena) {
}
