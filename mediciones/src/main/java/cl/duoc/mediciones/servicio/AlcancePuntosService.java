package cl.duoc.mediciones.servicio;

import java.util.List;
import java.util.Set;

import cl.duoc.mediciones.dto.PuntoCatalogoResponse;
import cl.duoc.mediciones.seguridad.JwtIdentity;
import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;

@Service
public class AlcancePuntosService {

    private final CatalogoPuntosClient catalogo;

    public AlcancePuntosService(CatalogoPuntosClient catalogo) {
        this.catalogo = catalogo;
    }

    public List<PuntoCatalogoResponse> catalogo(Jwt jwt) {
        return catalogo.listarPuntos(jwt);
    }

    public Set<Long> permitidos(Jwt jwt, List<PuntoCatalogoResponse> puntos) {
        if (JwtIdentity.esJefatura(jwt)) {
            return puntos.stream().map(PuntoCatalogoResponse::id)
                    .collect(java.util.stream.Collectors.toUnmodifiableSet());
        }
        if (JwtIdentity.esSupervisor(jwt)) {
            Set<Long> asignados = JwtIdentity.puntoIds(jwt);
            return puntos.stream().map(PuntoCatalogoResponse::id).filter(asignados::contains)
                    .collect(java.util.stream.Collectors.toUnmodifiableSet());
        }
        if (JwtIdentity.esOperario(jwt)) {
            Set<Long> granjas = JwtIdentity.granjaIds(jwt);
            return puntos.stream().filter(punto -> granjas.contains(punto.granjaId()))
                    .map(PuntoCatalogoResponse::id)
                    .collect(java.util.stream.Collectors.toUnmodifiableSet());
        }
        return Set.of();
    }

    public Set<Long> permitidos(Jwt jwt) {
        return permitidos(jwt, catalogo(jwt));
    }

    public boolean puedeAcceder(Jwt jwt, Long puntoId) {
        return permitidos(jwt).contains(puntoId);
    }
}
