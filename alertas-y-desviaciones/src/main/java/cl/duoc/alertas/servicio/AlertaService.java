package cl.duoc.alertas.servicio;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import cl.duoc.alertas.dto.AccionCorrectivaRequest;
import cl.duoc.alertas.dto.AccionCorrectivaResponse;
import cl.duoc.alertas.dto.AlertaResponse;
import cl.duoc.alertas.dto.CerrarAlertaRequest;
import cl.duoc.alertas.dto.CrearAlertaRequest;
import cl.duoc.alertas.dto.MedicionResumen;
import cl.duoc.alertas.dto.PuntoMedicionResumen;
import cl.duoc.alertas.error.ConflictoOperacionException;
import cl.duoc.alertas.error.RecursoNoEncontradoException;
import cl.duoc.alertas.modelo.AccionCorrectiva;
import cl.duoc.alertas.modelo.Alerta;
import cl.duoc.alertas.modelo.EstadoAlerta;
import cl.duoc.alertas.modelo.EstadoMedicion;
import cl.duoc.alertas.repositorio.AccionCorrectivaRepository;
import cl.duoc.alertas.repositorio.AlertaRepository;
import cl.duoc.alertas.seguridad.JwtIdentity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertaService {
    private final AlertaRepository alertas;
    private final AccionCorrectivaRepository acciones;
    private final MedicionesClient mediciones;
    private final CatalogoPuntosClient catalogo;

    public AlertaService(
            AlertaRepository alertas,
            AccionCorrectivaRepository acciones,
            MedicionesClient mediciones,
            CatalogoPuntosClient catalogo) {
        this.alertas = alertas;
        this.acciones = acciones;
        this.mediciones = mediciones;
        this.catalogo = catalogo;
    }

    @Transactional
    public AlertaResponse crearDesdeMedicion(CrearAlertaRequest solicitud) {
        if (solicitud.severidad() == EstadoMedicion.NORMAL) {
            throw new ConflictoOperacionException("No se puede generar una alerta para una medición normal");
        }
        var existente = alertas.findByMedicionId(solicitud.medicionId());
        if (existente.isPresent()) return respuesta(existente.get());
        Alerta alerta = new Alerta(
                solicitud.medicionId(), solicitud.puntoId(), solicitud.registradaPorUserId(),
                solicitud.severidad(), solicitud.tipo(), solicitud.fechaHora());
        return respuesta(alertas.save(alerta));
    }

    @Transactional(readOnly = true)
    public List<AlertaResponse> listar(
            Jwt jwt,
            Long granjaId,
            Long puntoId,
            EstadoAlerta estado,
            LocalDateTime fechaDesde,
            LocalDateTime fechaHasta) {
        Set<Long> permitidos = puntosPermitidos(jwt, granjaId, puntoId);
        if (permitidos.isEmpty()) return List.of();
        return alertas.findAllByPuntoIdIn(permitidos).stream()
                .filter(alerta -> estado == null || alerta.getEstado() == estado)
                .filter(alerta -> fechaDesde == null || !alerta.getFechaHora().isBefore(fechaDesde))
                .filter(alerta -> fechaHasta == null || !alerta.getFechaHora().isAfter(fechaHasta))
                .sorted((a, b) -> b.getFechaHora().compareTo(a.getFechaHora()))
                .map(this::respuesta)
                .toList();
    }

    @Transactional
    public AlertaResponse agregarAccion(Long id, AccionCorrectivaRequest solicitud, Jwt jwt) {
        Alerta alerta = buscarVisible(id, jwt);
        if (alerta.getEstado() == EstadoAlerta.CERRADA) {
            throw new ConflictoOperacionException("No se pueden agregar acciones a una alerta cerrada");
        }
        acciones.save(new AccionCorrectiva(alerta, JwtIdentity.userId(jwt), solicitud.descripcion().trim()));
        alertas.save(alerta);
        return respuesta(alerta);
    }

    @Transactional
    public AlertaResponse iniciarRevision(Long id, Jwt jwt) {
        Alerta alerta = buscarVisible(id, jwt);
        if (alerta.getEstado() != EstadoAlerta.ABIERTA) {
            throw new ConflictoOperacionException("Solo se puede iniciar la revisión de una alerta no corregida");
        }
        alerta.iniciarRevision();
        return respuesta(alertas.save(alerta));
    }

    @Transactional
    public AlertaResponse cerrar(Long id, CerrarAlertaRequest solicitud, Jwt jwt) {
        Alerta alerta = buscarVisible(id, jwt);
        if (alerta.getEstado() != EstadoAlerta.EN_PROCESO) {
            throw new ConflictoOperacionException("Solo se puede cerrar una alerta que esté en revisión");
        }
        boolean medicionOriginalCorregida =
                alerta.getMedicionId().equals(solicitud.medicionVerificacionId());
        if (!medicionOriginalCorregida && !acciones.existsByAlertaId(id)) {
            throw new ConflictoOperacionException("Registra una acción correctiva antes de cerrar la alerta");
        }

        MedicionResumen verificacion = mediciones.obtener(solicitud.medicionVerificacionId(), jwt);
        MedicionResumen origen = mediciones.obtener(alerta.getMedicionId(), jwt);
        if (!verificacion.puntoId().equals(alerta.getPuntoId())
                || verificacion.estado() != EstadoMedicion.NORMAL
                || (!medicionOriginalCorregida && !verificacion.fechaHora().isAfter(origen.fechaHora()))) {
            throw new ConflictoOperacionException(
                    "La medición corregida o de verificación debe ser NORMAL y pertenecer al mismo punto");
        }
        alerta.cerrar(JwtIdentity.userId(jwt), verificacion.id());
        alertas.save(alerta);
        return respuesta(alerta);
    }

    private Set<Long> puntosPermitidos(Jwt jwt, Long granjaId, Long puntoId) {
        if (JwtIdentity.esOperario(jwt) && granjaId != null
                && !JwtIdentity.granjaIds(jwt).contains(granjaId)) {
            return Set.of();
        }
        List<PuntoMedicionResumen> puntosCatalogo = null;
        if (JwtIdentity.esJefatura(jwt) || JwtIdentity.esOperario(jwt) || granjaId != null) {
            puntosCatalogo = catalogo.listar(jwt);
        }
        Set<Long> permitidos;
        if (JwtIdentity.esJefatura(jwt)) {
            permitidos = puntosCatalogo.stream()
                    .map(PuntoMedicionResumen::id)
                    .collect(java.util.stream.Collectors.toCollection(HashSet::new));
        } else if (JwtIdentity.esSupervisor(jwt)) {
            permitidos = new HashSet<>(JwtIdentity.puntoIds(jwt));
        } else if (JwtIdentity.esOperario(jwt)) {
            Set<Long> granjas = JwtIdentity.granjaIds(jwt);
            permitidos = puntosCatalogo.stream()
                    .filter(punto -> granjas.contains(punto.granjaId()))
                    .map(PuntoMedicionResumen::id)
                    .collect(java.util.stream.Collectors.toCollection(HashSet::new));
        } else {
            return Set.of();
        }

        if (granjaId != null) {
            Set<Long> puntosGranja = puntosCatalogo.stream()
                    .filter(punto -> granjaId.equals(punto.granjaId()))
                    .map(PuntoMedicionResumen::id)
                    .collect(java.util.stream.Collectors.toSet());
            permitidos.retainAll(puntosGranja);
        }
        if (puntoId != null) permitidos.retainAll(Set.of(puntoId));
        return permitidos;
    }

    private Alerta buscarVisible(Long id, Jwt jwt) {
        Alerta alerta = alertas.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Alerta no encontrada"));
        if (!puntosPermitidos(jwt, null, alerta.getPuntoId()).contains(alerta.getPuntoId())) {
            throw new RecursoNoEncontradoException("Alerta no encontrada");
        }
        return alerta;
    }

    private AlertaResponse respuesta(Alerta alerta) {
        List<AccionCorrectivaResponse> detalle = acciones
                .findAllByAlertaIdOrderByRegistradaEnAsc(alerta.getId())
                .stream().map(AccionCorrectivaResponse::desde).toList();
        return AlertaResponse.desde(alerta, detalle);
    }
}
