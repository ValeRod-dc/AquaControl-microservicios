package cl.duoc.mediciones.servicio;

import java.util.List;
import java.util.Set;

import cl.duoc.mediciones.dto.GranjaCatalogoResponse;
import cl.duoc.mediciones.dto.GranjaResponse;
import cl.duoc.mediciones.dto.PuntoCatalogoResponse;
import cl.duoc.mediciones.dto.PuntoMedicionResponse;
import cl.duoc.mediciones.seguridad.JwtIdentity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogoService {

    private final CatalogoPuntosClient catalogo;
    private final AlcancePuntosService alcance;

    public CatalogoService(
            CatalogoPuntosClient catalogo,
            AlcancePuntosService alcance) {
        this.catalogo = catalogo;
        this.alcance = alcance;
    }

    @Transactional(readOnly = true)
    public List<GranjaResponse> granjas(Jwt jwt) {
        List<GranjaCatalogoResponse> granjas = catalogo.listarGranjas(jwt);
        List<PuntoCatalogoResponse> puntosCatalogo = alcance.catalogo(jwt);
        Set<Long> permitidos = alcance.permitidos(jwt, puntosCatalogo);
        Set<Long> granjasVisibles = puntosCatalogo.stream()
                .filter(punto -> permitidos.contains(punto.id()))
                .map(punto -> punto.granjaId())
                .collect(java.util.stream.Collectors.toSet());
        return granjas.stream()
                .filter(granja -> JwtIdentity.esJefatura(jwt) || granjasVisibles.contains(granja.id()))
                .map(granja -> new GranjaResponse(granja.id(), granja.codigo(), granja.nombre()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PuntoMedicionResponse> puntos(Jwt jwt, Long granjaId) {
        List<cl.duoc.mediciones.dto.PuntoCatalogoResponse> catalogoPuntos = alcance.catalogo(jwt);
        Set<Long> permitidos = alcance.permitidos(jwt, catalogoPuntos);
        return catalogoPuntos.stream()
                .filter(punto -> permitidos.contains(punto.id()))
                .filter(punto -> granjaId == null || punto.granjaId().equals(granjaId))
                .map(punto -> new PuntoMedicionResponse(
                        punto.id(), punto.granjaId(), punto.granja(), punto.codigo(),
                        punto.galpon(), punto.nombre(), punto.tipo()))
                .toList();
    }
}
