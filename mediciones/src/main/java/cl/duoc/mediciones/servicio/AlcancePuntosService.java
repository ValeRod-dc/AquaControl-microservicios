package cl.duoc.mediciones.servicio;

import java.util.Set;
import java.util.stream.Collectors;

import cl.duoc.mediciones.modelo.PuntoMedicion;
import cl.duoc.mediciones.repositorio.PuntoMedicionRepository;
import cl.duoc.mediciones.seguridad.JwtIdentity;
import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;

@Service
public class AlcancePuntosService {

    private final PuntoMedicionRepository puntos;

    public AlcancePuntosService(PuntoMedicionRepository puntos) {
        this.puntos = puntos;
    }

    public Set<Long> permitidos(Jwt jwt) {
        if (JwtIdentity.esJefatura(jwt)) {
            return puntos.findAll().stream().map(PuntoMedicion::getId).collect(Collectors.toUnmodifiableSet());
        }
        if (JwtIdentity.esSupervisor(jwt)) {
            return puntos.findAllById(JwtIdentity.puntoIds(jwt)).stream()
                    .map(PuntoMedicion::getId).collect(Collectors.toUnmodifiableSet());
        }
        if (JwtIdentity.esOperario(jwt)) {
            return puntos.findAllByGranjaIdIn(JwtIdentity.granjaIds(jwt)).stream()
                    .map(PuntoMedicion::getId).collect(Collectors.toUnmodifiableSet());
        }
        return Set.of();
    }

    public boolean puedeAcceder(Jwt jwt, Long puntoId) {
        return permitidos(jwt).contains(puntoId);
    }
}
