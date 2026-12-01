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
import cl.duoc.alertas.error.ConflictoOperacionException;
import cl.duoc.alertas.error.RecursoNoEncontradoException;
import cl.duoc.alertas.modelo.AccionCorrectiva;
import cl.duoc.alertas.modelo.Alerta;
import cl.duoc.alertas.modelo.EstadoAlerta;
import cl.duoc.alertas.modelo.EstadoMedicion;
import cl.duoc.alertas.repositorio.AccionCorrectivaRepository;
import cl.duoc.alertas.repositorio.AlertaRepository;
import cl.duoc.alertas.seguridad.JwtIdentity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Service
public class AlertaService {
    private final AlertaRepository alertas;
    private final AccionCorrectivaRepository acciones;
    private final RestClient medicionesRestClient;

    public AlertaService(
            AlertaRepository alertas,
            AccionCorrectivaRepository acciones,
            RestClient medicionesRestClient) {
        this.alertas = alertas;
        this.acciones = acciones;
        this.medicionesRestClient = medicionesRestClient;
    }

    @Transactional
    public AlertaResponse crearDesdeMedicion(CrearAlertaRequest solicitud) {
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
        Set<Long> permitidos = new HashSet<>(JwtIdentity.puntoIds(jwt));
        if (puntoId != null) permitidos.retainAll(Set.of(puntoId));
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
        alerta.iniciarAtencion();
        alertas.save(alerta);
        return respuesta(alerta);
    }

    @Transactional
    public AlertaResponse cerrar(Long id, CerrarAlertaRequest solicitud, Jwt jwt) {
        Alerta alerta = buscarVisible(id, jwt);
        if (alerta.getEstado() == EstadoAlerta.CERRADA) {
            throw new ConflictoOperacionException("La alerta ya está cerrada");
        }
        if (!acciones.existsByAlertaId(id)) {
            throw new ConflictoOperacionException("Registra una acción correctiva antes de cerrar la alerta");
        }

        MedicionResumen verificacion = consultarMedicion(solicitud.medicionVerificacionId(), jwt);
        MedicionResumen origen = consultarMedicion(alerta.getMedicionId(), jwt);
        if (!verificacion.puntoId().equals(alerta.getPuntoId())
                || verificacion.estado() != EstadoMedicion.NORMAL
                || !verificacion.fechaHora().isAfter(origen.fechaHora())) {
            throw new ConflictoOperacionException(
                    "La verificación debe ser posterior, del mismo punto y tener cloro en rango normal");
        }
        alerta.cerrar(JwtIdentity.userId(jwt), verificacion.id());
        alertas.save(alerta);
        return respuesta(alerta);
    }

    private MedicionResumen consultarMedicion(Long id, Jwt jwt) {
        try {
            return medicionesRestClient.get()
                    .uri("/api/v1/mediciones/{id}", id)
                    .header("Authorization", "Bearer " + jwt.getTokenValue())
                    .retrieve()
                    .body(MedicionResumen.class);
        } catch (RestClientResponseException ex) {
            throw new RecursoNoEncontradoException("Medición no encontrada");
        }
    }

    private Alerta buscarVisible(Long id, Jwt jwt) {
        Alerta alerta = alertas.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Alerta no encontrada"));
        if (!JwtIdentity.puntoIds(jwt).contains(alerta.getPuntoId())) {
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
