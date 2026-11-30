package cl.duoc.usuariosacceso.dto;

import java.time.Instant;
import java.util.Set;

import cl.duoc.usuariosacceso.modelo.Usuario;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

public record UsuarioResponse(
        @Schema(description = "Identificador del usuario", example = "12")
        Long id,
        @Schema(description = "Nombre completo", example = "Juan Pérez")
        String nombre,
        @Schema(description = "Correo de acceso", example = "juan.perez@empresa.cl")
        String correo,
        @Schema(description = "Rol actual", example = "OPERARIO",
                allowableValues = {"OPERARIO", "SUPERVISOR", "JEFATURA"})
        String rol,
        @Schema(description = "Estado de la cuenta", example = "true")
        boolean activo,
        @ArraySchema(arraySchema = @Schema(description = "IDs de las granjas asignadas", example = "[1, 2]"),
                schema = @Schema(type = "integer", format = "int64", example = "1"))
        Set<Long> granjaIds,
        @ArraySchema(arraySchema = @Schema(description = "IDs de los puntos asignados", example = "[1, 2]"),
                schema = @Schema(type = "integer", format = "int64", example = "1"))
        Set<Long> puntoIds,
        @Schema(description = "Fecha de creación en UTC", example = "2026-11-30T16:30:00Z")
        Instant creadoEn,
        @Schema(description = "Fecha de última actualización en UTC", example = "2026-11-30T16:30:00Z")
        Instant actualizadoEn) {

    public static UsuarioResponse desde(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getNombre(), usuario.getCorreo(),
                usuario.getRol().getCodigo(), usuario.isActivo(), usuario.getGranjaIds(), usuario.getPuntoIds(),
                usuario.getCreadoEn(), usuario.getActualizadoEn());
    }
}
