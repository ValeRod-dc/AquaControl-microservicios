package cl.duoc.usuariosacceso.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record LoginRequest(
        @Schema(description = "Correo de la cuenta", example = "jefatura@empresa.cl")
        @NotBlank @Email @Size(max = 254) String correo,
        @Schema(description = "Contraseña de la cuenta", example = "12345678", format = "password")
        @NotBlank @Size(max = 72) String contrasena) {
}
