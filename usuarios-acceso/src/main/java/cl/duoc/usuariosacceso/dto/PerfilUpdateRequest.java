package cl.duoc.usuariosacceso.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record PerfilUpdateRequest(
        @Schema(description = "Nombre completo", example = "Juan Pérez")
        @NotBlank @Size(max = 150) String nombre,
        @Schema(description = "Correo de contacto", example = "juan.perez@empresa.cl")
        @NotBlank @Email @Size(max = 254) String correo) {
}
