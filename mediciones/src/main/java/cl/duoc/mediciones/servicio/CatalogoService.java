package cl.duoc.mediciones.servicio;

import java.util.List;
import java.util.Set;

import cl.duoc.mediciones.dto.GranjaResponse;
import cl.duoc.mediciones.dto.PuntoMedicionResponse;
import cl.duoc.mediciones.modelo.Granja;
import cl.duoc.mediciones.repositorio.GranjaRepository;
import cl.duoc.mediciones.repositorio.PuntoMedicionRepository;
import cl.duoc.mediciones.seguridad.JwtIdentity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogoService {

    private final GranjaRepository granjas;
    private final PuntoMedicionRepository puntos;
    private final AlcancePuntosService alcance;

    public CatalogoService(
            GranjaRepository granjas,
            PuntoMedicionRepository puntos,
            AlcancePuntosService alcance) {
        this.granjas = granjas;
        this.puntos = puntos;
        this.alcance = alcance;
    }

    @Transactional(readOnly = true)
    public List<GranjaResponse> granjas(Jwt jwt) {
        Set<Long> visibles = puntos.findAllById(alcance.permitidos(jwt)).stream()
                .map(punto -> punto.getGranja().getId())
                .collect(java.util.stream.Collectors.toSet());
        return granjas.findAll().stream()
                .filter(granja -> JwtIdentity.esJefatura(jwt) || visibles.contains(granja.getId()))
                .map(GranjaResponse::desde)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PuntoMedicionResponse> puntos(Jwt jwt, Long granjaId) {
        Set<Long> permitidos = alcance.permitidos(jwt);
        return puntos.findAll().stream()
                .filter(punto -> permitidos.contains(punto.getId()))
                .filter(punto -> granjaId == null || punto.getGranja().getId().equals(granjaId))
                .map(PuntoMedicionResponse::desde)
                .toList();
    }
}
