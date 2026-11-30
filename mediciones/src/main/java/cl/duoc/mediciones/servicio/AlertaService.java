package cl.duoc.mediciones.servicio;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import cl.duoc.mediciones.dto.AccionCorrectivaRequest;
import cl.duoc.mediciones.dto.AccionCorrectivaResponse;
import cl.duoc.mediciones.dto.AlertaResponse;
import cl.duoc.mediciones.dto.CerrarAlertaRequest;
import cl.duoc.mediciones.error.ConflictoOperacionException;
import cl.duoc.mediciones.error.RecursoNoEncontradoException;
import cl.duoc.mediciones.modelo.AccionCorrectiva;
import cl.duoc.mediciones.modelo.Alerta;
import cl.duoc.mediciones.modelo.EstadoAlerta;
import cl.duoc.mediciones.modelo.EstadoMedicion;
import cl.duoc.mediciones.repositorio.AccionCorrectivaRepository;
import cl.duoc.mediciones.repositorio.AlertaRepository;
import cl.duoc.mediciones.repositorio.MedicionRepository;
import cl.duoc.mediciones.repositorio.PuntoMedicionRepository;
import cl.duoc.mediciones.seguridad.JwtIdentity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertaService {

    private final AlertaRepository alertas;
    private final AccionCorrectivaRepository acciones;
    private final MedicionRepository mediciones;
    private final PuntoMedicionRepository puntos;
    private final AlcancePuntosService alcance;

    public AlertaService(
            AlertaRepository alertas,
            AccionCorrectivaRepository acciones,
            MedicionRepository mediciones,
            PuntoMedicionRepository puntos,
            AlcancePuntosService alcance) {
        this.alertas = alertas;
        this.acciones = acciones;
        this.mediciones = mediciones;
        this.puntos = puntos;
        this.alcance = alcance;
    }

    @Transactional(readOnly = true)
    public List<AlertaResponse> listar(
            Jwt jwt,
            Long granjaId,
            Long puntoId,
            EstadoAlerta estado,
            LocalDateTime fechaDesde,
            LocalDateTime fechaHasta) {
        Set<Long> permitidos = filtrarPuntos(jwt, granjaId, puntoId);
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
    public AlertaResponse agregarAccion(
            Long alertaId, AccionCorrectivaRequest solicitud, Jwt jwt) {
        Alerta alerta = buscarVisible(alertaId, jwt);
        if (alerta.getEstado() == EstadoAlerta.CERRADA) {
            throw new ConflictoOperacionException("No se pueden agregar acciones a una alerta cerrada");
        }
        acciones.save(new AccionCorrectiva(
                alerta, JwtIdentity.userId(jwt), solicitud.descripcion().trim()));
        alerta.iniciarAtencion();
        alertas.save(alerta);
        return respuesta(alerta);
    }

    @Transactional
    public AlertaResponse cerrar(Long alertaId, CerrarAlertaRequest solicitud, Jwt jwt) {
        Alerta alerta = buscarVisible(alertaId, jwt);
        if (alerta.getEstado() == EstadoAlerta.CERRADA) {
            throw new ConflictoOperacionException("La alerta ya está cerrada");
        }
        if (!acciones.existsByAlertaId(alertaId)) {
            throw new ConflictoOperacionException(
                    "Registra una acción correctiva antes de cerrar la alerta");
        }
        var verificacion = mediciones.findById(solicitud.medicionVerificacionId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Medición de verificación no encontrada"));
        var medicionOrigen = mediciones.findById(alerta.getMedicionId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Medición asociada no encontrada"));
        if (!verificacion.getPuntoId().equals(alerta.getPuntoId())
                || verificacion.getEstado() != EstadoMedicion.NORMAL
                || !verificacion.getFechaHora().isAfter(medicionOrigen.getFechaHora())) {
            throw new ConflictoOperacionException(
                    "La verificación debe ser posterior, del mismo punto y tener cloro en rango normal");
        }
        alerta.cerrar(JwtIdentity.userId(jwt), verificacion.getId());
        alertas.save(alerta);
        return respuesta(alerta);
    }

    private Alerta buscarVisible(Long id, Jwt jwt) {
        Alerta alerta = alertas.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Alerta no encontrada"));
        if (!alcance.puedeAcceder(jwt, alerta.getPuntoId())) {
            throw new RecursoNoEncontradoException("Alerta no encontrada");
        }
        return alerta;
    }

    private Set<Long> filtrarPuntos(Jwt jwt, Long granjaId, Long puntoId) {
        Set<Long> resultado = new java.util.HashSet<>(alcance.permitidos(jwt));
        if (granjaId != null) {
            Set<Long> puntosGranja = puntos.findAllByGranjaIdIn(List.of(granjaId)).stream()
                    .map(punto -> punto.getId()).collect(java.util.stream.Collectors.toSet());
            resultado.retainAll(puntosGranja);
        }
        if (puntoId != null) resultado.retainAll(Set.of(puntoId));
        return resultado;
    }

    private AlertaResponse respuesta(Alerta alerta) {
        List<AccionCorrectivaResponse> detalle = acciones
                .findAllByAlertaIdOrderByRegistradaEnAsc(alerta.getId()).stream()
                .map(AccionCorrectivaResponse::desde)
                .toList();
        return AlertaResponse.desde(alerta, detalle);
    }
}
