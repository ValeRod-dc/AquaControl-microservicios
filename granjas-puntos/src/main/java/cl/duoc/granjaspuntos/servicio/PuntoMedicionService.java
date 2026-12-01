package cl.duoc.granjaspuntos.servicio;

import java.util.List;

import cl.duoc.granjaspuntos.dto.PuntoMedicionRequest;
import cl.duoc.granjaspuntos.dto.PuntoMedicionResponse;
import cl.duoc.granjaspuntos.error.ConflictoOperacionException;
import cl.duoc.granjaspuntos.error.RecursoNoEncontradoException;
import cl.duoc.granjaspuntos.modelo.Granja;
import cl.duoc.granjaspuntos.modelo.PuntoMedicion;
import cl.duoc.granjaspuntos.repositorio.GranjaRepository;
import cl.duoc.granjaspuntos.repositorio.PuntoMedicionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PuntoMedicionService {

    private final PuntoMedicionRepository puntos;
    private final GranjaRepository granjas;

    public PuntoMedicionService(PuntoMedicionRepository puntos, GranjaRepository granjas) {
        this.puntos = puntos;
        this.granjas = granjas;
    }

    @Transactional(readOnly = true)
    public List<PuntoMedicionResponse> listar(Long granjaId) {
        List<PuntoMedicion> resultado = granjaId == null
                ? puntos.findAllByOrderByCodigo()
                : puntos.findByGranjaIdOrderByCodigo(buscarGranja(granjaId).getId());
        return resultado.stream().map(PuntoMedicionResponse::desde).toList();
    }

    @Transactional(readOnly = true)
    public PuntoMedicionResponse obtener(Long id) {
        return PuntoMedicionResponse.desde(buscarEntidad(id));
    }

    @Transactional
    public PuntoMedicionResponse crear(PuntoMedicionRequest solicitud) {
        Granja granja = buscarGranja(solicitud.granjaId());
        String codigo = solicitud.codigo().trim();
        if (puntos.existsByCodigo(codigo)) {
            throw new ConflictoOperacionException("Ya existe un punto de medición con el código " + codigo);
        }
        PuntoMedicion punto = new PuntoMedicion(
                granja,
                codigo,
                solicitud.nombre().trim(),
                solicitud.galpon().trim(),
                solicitud.tipo().trim().toUpperCase());
        return PuntoMedicionResponse.desde(puntos.save(punto));
    }

    @Transactional
    public PuntoMedicionResponse actualizar(Long id, PuntoMedicionRequest solicitud) {
        PuntoMedicion punto = buscarEntidad(id);
        Granja granja = buscarGranja(solicitud.granjaId());
        String codigo = solicitud.codigo().trim();
        if (puntos.existsByCodigoAndIdNot(codigo, id)) {
            throw new ConflictoOperacionException("Ya existe otro punto de medición con el código " + codigo);
        }
        punto.setGranja(granja);
        punto.setCodigo(codigo);
        punto.setNombre(solicitud.nombre().trim());
        punto.setGalpon(solicitud.galpon().trim());
        punto.setTipo(solicitud.tipo().trim().toUpperCase());
        return PuntoMedicionResponse.desde(puntos.save(punto));
    }

    @Transactional
    public void eliminar(Long id) {
        puntos.delete(buscarEntidad(id));
    }

    private PuntoMedicion buscarEntidad(Long id) {
        return puntos.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el punto de medición con id " + id));
    }

    private Granja buscarGranja(Long granjaId) {
        return granjas.findById(granjaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la granja con id " + granjaId));
    }
}
