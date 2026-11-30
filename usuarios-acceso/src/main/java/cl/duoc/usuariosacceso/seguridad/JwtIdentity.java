package cl.duoc.usuariosacceso.seguridad;

import org.springframework.security.oauth2.jwt.Jwt;

public final class JwtIdentity {

    private JwtIdentity() {
    }

    public static long userId(Jwt jwt) {
        Object claim = jwt.getClaims().get("userId");
        if (claim instanceof Number id) {
            return id.longValue();
        }
        throw new IllegalStateException("El token no contiene un identificador de usuario válido");
    }
}
