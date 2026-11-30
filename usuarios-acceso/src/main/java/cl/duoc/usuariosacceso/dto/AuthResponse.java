package cl.duoc.usuariosacceso.dto;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

public record AuthResponse(
        @Schema(description = "JWT de acceso devuelto al iniciar sesión",
                example = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJqZWZhdHVyYUBlbXByZXNhLmNsIn0.ejemplo")
        String accessToken,
        @Schema(description = "Tipo de token", example = "Bearer")
        String tokenType,
        @Schema(description = "Fecha y hora de expiración del token en UTC",
                example = "2026-11-30T16:45:00Z", format = "date-time")
        Instant expiresAt,
        @Schema(description = "Datos públicos del usuario autenticado")
        UsuarioResponse usuario) {
}
