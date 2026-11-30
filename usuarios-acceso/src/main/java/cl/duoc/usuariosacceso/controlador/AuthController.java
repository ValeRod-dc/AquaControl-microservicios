package cl.duoc.usuariosacceso.controlador;

import cl.duoc.usuariosacceso.dto.AuthResponse;
import cl.duoc.usuariosacceso.dto.LoginRequest;
import cl.duoc.usuariosacceso.dto.UsuarioResponse;
import cl.duoc.usuariosacceso.seguridad.JwtIdentity;
import cl.duoc.usuariosacceso.servicio.AuthService;
import cl.duoc.usuariosacceso.servicio.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService auth;
    private final UsuarioService usuarios;

    public AuthController(AuthService auth, UsuarioService usuarios) {
        this.auth = auth;
        this.usuarios = usuarios;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión y obtener un JWT")
    public AuthResponse iniciarSesion(@Valid @RequestBody LoginRequest solicitud) {
        return auth.iniciarSesion(solicitud);
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Consultar el usuario del token actual")
    public UsuarioResponse sesion(@AuthenticationPrincipal Jwt jwt) {
        return usuarios.buscar(JwtIdentity.userId(jwt));
    }
}
