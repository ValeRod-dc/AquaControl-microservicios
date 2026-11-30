package cl.duoc.usuariosacceso.dto;

import java.util.Set;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

public record UsuarioCreateRequest(
        @Schema(description = "Nombre completo del usuario", example = "Juan Pérez")
        @NotBlank @Size(max = 150) String nombre,
        @Schema(description = "Correo único para iniciar sesión", example = "juan.perez@empresa.cl")
        @NotBlank @Email @Size(max = 254) String correo,
        @Schema(description = "Contraseña inicial (mínimo 8 caracteres)", example = "Operario123!", format = "password")
        @NotBlank @Size(min = 8, max = 72) String contrasena,
        @Schema(description = "Rol asignado al usuario", example = "OPERARIO",
                allowableValues = {"OPERARIO", "SUPERVISOR", "JEFATURA"})
        @NotBlank @Pattern(regexp = "OPERARIO|SUPERVISOR|JEFATURA") String rol,
        @ArraySchema(arraySchema = @Schema(description = "IDs de las granjas asignadas", example = "[1, 2]"),
                schema = @Schema(type = "integer", format = "int64", example = "1"))
        @NotNull Set<Long> granjaIds,
        @ArraySchema(arraySchema = @Schema(description = "IDs de puntos asignados, principalmente para supervisores",
                example = "[1, 2]"),
                schema = @Schema(type = "integer", format = "int64", example = "1"))
        Set<Long> puntoIds) {
}
