package cl.duoc.granjaspuntos.servicio;

import java.util.List;

import cl.duoc.granjaspuntos.dto.GranjaRequest;
import cl.duoc.granjaspuntos.dto.GranjaResponse;
import cl.duoc.granjaspuntos.dto.PuntoMedicionResponse;
import cl.duoc.granjaspuntos.error.ConflictoOperacionException;
import cl.duoc.granjaspuntos.error.RecursoNoEncontradoException;
import cl.duoc.granjaspuntos.modelo.Granja;
import cl.duoc.granjaspuntos.repositorio.GranjaRepository;
import cl.duoc.granjaspuntos.repositorio.PuntoMedicionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GranjaService {

    private final GranjaRepository granjas;
    private final PuntoMedicionRepository puntos;

    public GranjaService(GranjaRepository granjas, PuntoMedicionRepository puntos) {
        this.granjas = granjas;
        this.puntos = puntos;
    }

    @Transactional(readOnly = true)
    public List<GranjaResponse> listar() {
        return granjas.findAll().stream().map(GranjaResponse::desde).toList();
    }

    @Transactional(readOnly = true)
    public GranjaResponse obtener(Long id) {
        return GranjaResponse.desde(buscarEntidad(id));
    }

    @Transactional(readOnly = true)
    public List<PuntoMedicionResponse> puntosDeGranja(Long id) {
        buscarEntidad(id);
        return puntos.findByGranjaIdOrderByCodigo(id).stream().map(PuntoMedicionResponse::desde).toList();
    }

    @Transactional
    public GranjaResponse crear(GranjaRequest solicitud) {
        String codigo = solicitud.codigo().trim();
        if (granjas.existsByCodigo(codigo)) {
            throw new ConflictoOperacionException("Ya existe una granja con el código " + codigo);
        }
        Granja granja = new Granja(
                codigo,
                solicitud.nombre().trim(),
                solicitud.ubicacion().trim(),
                solicitud.latitud(),
                solicitud.longitud());
        return GranjaResponse.desde(granjas.save(granja));
    }

    @Transactional
    public GranjaResponse actualizar(Long id, GranjaRequest solicitud) {
        Granja granja = buscarEntidad(id);
        String codigo = solicitud.codigo().trim();
        if (granjas.existsByCodigoAndIdNot(codigo, id)) {
            throw new ConflictoOperacionException("Ya existe otra granja con el código " + codigo);
        }
        granja.setCodigo(codigo);
        granja.setNombre(solicitud.nombre().trim());
        granja.setUbicacion(solicitud.ubicacion().trim());
        granja.setLatitud(solicitud.latitud());
        granja.setLongitud(solicitud.longitud());
        return GranjaResponse.desde(granjas.save(granja));
    }

    @Transactional
    public void eliminar(Long id) {
        Granja granja = buscarEntidad(id);
        if (puntos.existsByGranjaId(id)) {
            throw new ConflictoOperacionException(
                    "No se puede eliminar la granja porque tiene puntos de medición asociados");
        }
        granjas.delete(granja);
    }

    private Granja buscarEntidad(Long id) {
        return granjas.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la granja con id " + id));
    }
}
