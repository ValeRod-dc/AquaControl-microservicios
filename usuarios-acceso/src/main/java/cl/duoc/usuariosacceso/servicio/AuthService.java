package cl.duoc.usuariosacceso.servicio;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.usuariosacceso.dto.AuthResponse;
import cl.duoc.usuariosacceso.dto.LoginRequest;
import cl.duoc.usuariosacceso.dto.UsuarioResponse;
import cl.duoc.usuariosacceso.error.RecursoNoEncontradoException;
import cl.duoc.usuariosacceso.modelo.Usuario;
import cl.duoc.usuariosacceso.repositorio.UsuarioRepository;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;
    private final UsuarioRepository usuarios;
    private final Duration duracionToken;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtEncoder jwtEncoder,
            UsuarioRepository usuarios,
            @Value("${security.jwt.access-token-ttl:PT15M}") Duration duracionToken) {
        this.authenticationManager = authenticationManager;
        this.jwtEncoder = jwtEncoder;
        this.usuarios = usuarios;
        this.duracionToken = duracionToken;
        if (duracionToken.isZero() || duracionToken.isNegative()) {
            throw new IllegalStateException("La duración del token JWT debe ser positiva");
        }
    }

    @Transactional(readOnly = true)
    public AuthResponse iniciarSesion(LoginRequest solicitud) {
        String correo = solicitud.correo().trim().toLowerCase();
        Authentication autenticacion = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(correo, solicitud.contrasena()));
        Usuario usuario = usuarios.findByCorreoIgnoreCase(autenticacion.getName())
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        Instant ahora = Instant.now();
        Instant vence = ahora.plus(duracionToken);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("usuarios-acceso")
                .issuedAt(ahora)
                .expiresAt(vence)
                .subject(usuario.getCorreo())
                .claim("userId", usuario.getId())
                .claim("name", usuario.getNombre())
                .claim("roles", List.of("ROLE_" + usuario.getRol().getCodigo()))
                .claim("granjaIds", usuario.getGranjaIds())
                .claim("puntoIds", usuario.getPuntoIds())
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                claims)).getTokenValue();
        return new AuthResponse(token, "Bearer", vence, UsuarioResponse.desde(usuario));
    }
}
