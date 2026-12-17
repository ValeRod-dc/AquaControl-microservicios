package cl.duoc.usuariosacceso.controlador;

import java.util.List;

import cl.duoc.usuariosacceso.dto.PerfilUpdateRequest;
import cl.duoc.usuariosacceso.dto.CambiarPasswordRequest;
import cl.duoc.usuariosacceso.dto.UsuarioCreateRequest;
import cl.duoc.usuariosacceso.dto.UsuarioResponse;
import cl.duoc.usuariosacceso.dto.UsuarioUpdateRequest;
import cl.duoc.usuariosacceso.seguridad.JwtIdentity;
import cl.duoc.usuariosacceso.servicio.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/usuarios")
@SecurityRequirement(name = "bearerAuth")
public class UsuarioController {

    private final UsuarioService usuarios;

    public UsuarioController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping("/me")
    @Operation(summary = "Consultar el perfil propio")
    public UsuarioResponse perfil(@AuthenticationPrincipal Jwt jwt) {
        return usuarios.buscar(JwtIdentity.userId(jwt));
    }

    @PutMapping("/me")
    @Operation(summary = "Actualizar nombre y correo del perfil propio")
    public UsuarioResponse actualizarPerfil(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PerfilUpdateRequest solicitud) {
        return usuarios.actualizarPerfil(JwtIdentity.userId(jwt), solicitud);
    }

    @PutMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cambiar la contraseña propia verificando la contraseña actual")
    public void cambiarContrasena(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CambiarPasswordRequest solicitud) {
        usuarios.cambiarContrasena(JwtIdentity.userId(jwt), solicitud);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ROLE_JEFATURA')")
    @Operation(summary = "Listar usuarios (solo jefatura)")
    public List<UsuarioResponse> listar() {
        return usuarios.listar();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_JEFATURA')")
    @Operation(summary = "Consultar usuario por ID (solo jefatura)")
    public UsuarioResponse buscar(
            @Parameter(description = "Identificador del usuario", example = "12")
            @PathVariable Long id) {
        return usuarios.buscar(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_JEFATURA')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear usuario con rol y granjas asignadas (solo jefatura)")
    public UsuarioResponse crear(
            @Valid @RequestBody UsuarioCreateRequest solicitud,
            @AuthenticationPrincipal Jwt jwt) {
        return usuarios.crear(solicitud, jwt);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_JEFATURA')")
    @Operation(summary = "Actualizar usuario (solo jefatura)")
    public UsuarioResponse actualizar(
            @Parameter(description = "Identificador del usuario", example = "12")
            @PathVariable Long id,
            @Valid @RequestBody UsuarioUpdateRequest solicitud,
            @AuthenticationPrincipal Jwt jwt) {
        return usuarios.actualizar(id, solicitud, jwt);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_JEFATURA')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Desactivar usuario sin borrar su historial (solo jefatura)")
    public void desactivar(
            @Parameter(description = "Identificador del usuario", example = "12")
            @PathVariable Long id) {
        usuarios.desactivar(id);
    }
}
