package cl.duoc.mediciones.seguridad;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.oauth2.jwt.Jwt;

public final class JwtIdentity {

    private JwtIdentity() {
    }

    public static long userId(Jwt jwt) {
        Object claim = jwt.getClaims().get("userId");
        if (claim instanceof Number id && id.longValue() > 0) {
            return id.longValue();
        }
        throw new IllegalStateException("El token no contiene un identificador de usuario válido");
    }

    public static boolean esOperario(Jwt jwt) {
        return tieneRol(jwt, "ROLE_OPERARIO");
    }

    public static boolean esSupervisor(Jwt jwt) {
        return tieneRol(jwt, "ROLE_SUPERVISOR");
    }

    public static boolean esJefatura(Jwt jwt) {
        return tieneRol(jwt, "ROLE_JEFATURA");
    }

    public static Set<Long> granjaIds(Jwt jwt) {
        return ids(jwt, "granjaIds");
    }

    public static Set<Long> puntoIds(Jwt jwt) {
        return ids(jwt, "puntoIds");
    }

    private static boolean tieneRol(Jwt jwt, String rolBuscado) {
        Object rolesClaim = jwt.getClaims().get("roles");
        if (!(rolesClaim instanceof Iterable<?> roles)) {
            return false;
        }
        for (Object role : roles) {
            if (rolBuscado.equals(role)) {
                return true;
            }
        }
        return false;
    }

    private static Set<Long> ids(Jwt jwt, String nombreClaim) {
        Object claim = jwt.getClaims().get(nombreClaim);
        if (!(claim instanceof Collection<?> valores)) return Set.of();
        return valores.stream()
                .filter(Number.class::isInstance)
                .map(Number.class::cast)
                .map(Number::longValue)
                .filter(id -> id > 0)
                .collect(Collectors.toUnmodifiableSet());
    }
}
