package cl.duoc.mediciones.servicio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import cl.duoc.mediciones.dto.ReportePuntoResponse;
import cl.duoc.mediciones.dto.ActualizarMedicionRequest;
import cl.duoc.mediciones.dto.CrearMedicionRequest;
import cl.duoc.mediciones.dto.HistorialCorreccionResponse;
import cl.duoc.mediciones.dto.MedicionResponse;
import cl.duoc.mediciones.dto.PaginaMedicionesResponse;
import cl.duoc.mediciones.dto.ReporteMedicionesResponse;
import cl.duoc.mediciones.dto.PuntoCatalogoResponse;
import cl.duoc.mediciones.dto.AlertaCatalogoResponse;
import cl.duoc.mediciones.dto.CrearAlertaRequest;
import cl.duoc.mediciones.error.RecursoNoEncontradoException;
import cl.duoc.mediciones.error.ConflictoOperacionException;
import cl.duoc.mediciones.modelo.EstadoMedicion;
import cl.duoc.mediciones.modelo.Medicion;
import cl.duoc.mediciones.modelo.MedicionCorreccion;
import cl.duoc.mediciones.modelo.PuntoMedicion;
import cl.duoc.mediciones.repositorio.MedicionCorreccionRepository;
import cl.duoc.mediciones.repositorio.MedicionRepository;
import cl.duoc.mediciones.seguridad.JwtIdentity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.oauth2.jwt.Jwt;

@Service
public class MedicionService {

    private final MedicionRepository mediciones;
    private final MedicionCorreccionRepository correcciones;
    private final AlcancePuntosService alcance;
    private final AlertasClient alertasRemotas;

    public MedicionService(
            MedicionRepository mediciones,
            MedicionCorreccionRepository correcciones,
            AlcancePuntosService alcance,
            AlertasClient alertasRemotas) {
        this.mediciones = mediciones;
        this.correcciones = correcciones;
        this.alcance = alcance;
        this.alertasRemotas = alertasRemotas;
    }

    @Transactional
    public MedicionResponse crear(CrearMedicionRequest solicitud, Jwt jwt) {
        if (JwtIdentity.esJefatura(jwt)) {
            throw new AccessDeniedException("Jefatura tiene acceso de consulta, no de registro");
        }
        Long usuarioId = JwtIdentity.userId(jwt);
        if (solicitud.clientRequestId() != null) {
            var existente = mediciones.findByClientRequestId(solicitud.clientRequestId());
            if (existente.isPresent()) {
                if (!existente.get().getRegistradoPorUserId().equals(usuarioId)) {
                    throw new ConflictoOperacionException(
                            "La clave de solicitud ya fue utilizada por otro usuario");
                }
                return MedicionResponse.desde(existente.get());
            }
        }
        validarPuntoAsignado(solicitud.puntoId(), jwt);

        Medicion medicion = new Medicion(
                solicitud.puntoId(),
                usuarioId,
                solicitud.cloroLibre(),
                solicitud.ph(),
                solicitud.temperatura(),
                solicitud.turbidez(),
                solicitud.fechaHora() == null ? LocalDateTime.now() : solicitud.fechaHora(),
                calcularEstado(solicitud.cloroLibre()),
                solicitud.observaciones() == null ? "" : solicitud.observaciones().trim(),
                null,
                solicitud.clientRequestId());
        return MedicionResponse.desde(guardarConAlerta(medicion));
    }

    @Transactional(readOnly = true)
    public PaginaMedicionesResponse listar(
            Jwt jwt,
            Long puntoId,
            Long granjaId,
            EstadoMedicion estado,
            LocalDateTime fechaDesde,
            LocalDateTime fechaHasta,
            int pagina,
            int tamano) {
        CatalogoAlcance catalogo = cargarAlcance(jwt, granjaId, puntoId);
        if (catalogo.permitidos().isEmpty()) {
            return new PaginaMedicionesResponse(List.of(), pagina, tamano, 0, 0);
        }
        Page<Medicion> resultados = mediciones.buscar(
                catalogo.permitidos(),
                puntoId,
                estado,
                fechaDesde,
                fechaHasta,
                PageRequest.of(pagina, tamano, Sort.by(Sort.Direction.DESC, "fechaHora")
                        .and(Sort.by(Sort.Direction.DESC, "id"))));
        return new PaginaMedicionesResponse(
                resultados.getContent().stream().map(MedicionResponse::desde).toList(),
                resultados.getNumber(),
                resultados.getSize(),
                resultados.getTotalElements(),
                resultados.getTotalPages());
    }

    @Transactional(readOnly = true)
    public MedicionResponse buscar(Long id, Jwt jwt) {
        Medicion medicion = mediciones.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Medición no encontrada"));
        if (!alcance.puedeAcceder(jwt, medicion.getPuntoId())) {
            throw new RecursoNoEncontradoException("Medición no encontrada");
        }
        return MedicionResponse.desde(medicion);
    }

    @Transactional
    public MedicionResponse actualizar(Long id, ActualizarMedicionRequest solicitud, Jwt jwt) {
        Medicion medicion = mediciones.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Medición no encontrada"));
        if (!alcance.puedeAcceder(jwt, medicion.getPuntoId())) {
            throw new RecursoNoEncontradoException("Medición no encontrada");
        }
        EstadoMedicion estadoNuevo = calcularEstado(solicitud.cloroLibre());
        String observacionesNuevas =
                solicitud.observaciones() == null ? "" : solicitud.observaciones().trim();
        correcciones.save(new MedicionCorreccion(
                medicion,
                JwtIdentity.userId(jwt),
                solicitud.cloroLibre(),
                solicitud.ph(),
                solicitud.temperatura(),
                solicitud.turbidez(),
                observacionesNuevas,
                estadoNuevo));
        medicion.corregir(
                solicitud.cloroLibre(),
                solicitud.ph(),
                solicitud.temperatura(),
                solicitud.turbidez(),
                observacionesNuevas,
                estadoNuevo);
        return MedicionResponse.desde(mediciones.save(medicion));
    }

    @Transactional(readOnly = true)
    public List<HistorialCorreccionResponse> historialCorrecciones(Long id, Jwt jwt) {
        Medicion medicion = mediciones.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Medición no encontrada"));
        if (!alcance.puedeAcceder(jwt, medicion.getPuntoId())) {
            throw new RecursoNoEncontradoException("Medición no encontrada");
        }
        return correcciones.findAllByMedicion_IdOrderByCorregidoEnAscIdAsc(id).stream()
                .map(HistorialCorreccionResponse::desde)
                .toList();
    }

    @Transactional(readOnly = true)
    public ReporteMedicionesResponse reportar(
            Jwt jwt,
            Long granjaId,
            Long puntoId,
            LocalDateTime fechaDesde,
            LocalDateTime fechaHasta) {
        if (fechaDesde != null && fechaHasta != null && fechaDesde.isAfter(fechaHasta)) {
            throw new ConflictoOperacionException("fechaDesde no puede ser posterior a fechaHasta");
        }
        CatalogoAlcance catalogo = cargarAlcance(jwt, granjaId, puntoId);
        if (catalogo.permitidos().isEmpty()) return reporteVacio(fechaDesde, fechaHasta, granjaId, puntoId);
        Page<Medicion> pagina = mediciones.buscar(
                catalogo.permitidos(),
                puntoId,
                null,
                fechaDesde,
                fechaHasta,
                org.springframework.data.domain.Pageable.unpaged());

        if (pagina.isEmpty()) return reporteVacio(fechaDesde, fechaHasta, granjaId, puntoId);

        Map<String, Long> porEstado = new java.util.LinkedHashMap<>();
        porEstado.put("NORMAL", 0L);
        porEstado.put("ADVERTENCIA", 0L);
        porEstado.put("CRITICO", 0L);

        BigDecimal cloro = BigDecimal.ZERO;
        BigDecimal ph = BigDecimal.ZERO;
        BigDecimal temperatura = BigDecimal.ZERO;
        BigDecimal turbidez = BigDecimal.ZERO;
        long medicionesConTemperatura = 0;
        long medicionesConTurbidez = 0;
        BigDecimal minimoCloro = null;
        BigDecimal maximoCloro = null;
        for (Medicion medicion : pagina.getContent()) {
            cloro = cloro.add(medicion.getCloroLibre());
            ph = ph.add(medicion.getPh());
            if (medicion.getTemperatura() != null) {
                temperatura = temperatura.add(medicion.getTemperatura());
                medicionesConTemperatura++;
            }
            if (medicion.getTurbidez() != null) {
                turbidez = turbidez.add(medicion.getTurbidez());
                medicionesConTurbidez++;
            }
            minimoCloro = minimoCloro == null || medicion.getCloroLibre().compareTo(minimoCloro) < 0
                    ? medicion.getCloroLibre() : minimoCloro;
            maximoCloro = maximoCloro == null || medicion.getCloroLibre().compareTo(maximoCloro) > 0
                    ? medicion.getCloroLibre() : maximoCloro;
            porEstado.computeIfPresent(medicion.getEstado().name(),
                    (estado, cantidad) -> cantidad + 1);
        }

        long cantidad = pagina.getTotalElements();
        List<ReportePuntoResponse> comparacion = compararPorPunto(pagina.getContent(), catalogo.puntos());
        List<AlertaCatalogoResponse> alertasPeriodo =
                alertasRemotas.listar(jwt, granjaId, puntoId, fechaDesde, fechaHasta);
        long cerradas = alertasPeriodo.stream().filter(alerta -> "CERRADA".equals(alerta.estado())).count();
        long abiertas = alertasPeriodo.size() - cerradas;
        long accionesTotales = alertasPeriodo.stream()
                .mapToLong(alerta -> alerta.acciones() == null ? 0 : alerta.acciones().size())
                .sum();
        return new ReporteMedicionesResponse(
                fechaDesde,
                fechaHasta,
                granjaId,
                puntoId,
                cantidad,
                promedio(cloro, cantidad, 2),
                minimoCloro,
                maximoCloro,
                promedio(ph, cantidad, 2),
                promedio(temperatura, medicionesConTemperatura, 2),
                promedio(turbidez, medicionesConTurbidez, 3),
                porEstado,
                comparacion,
                abiertas,
                cerradas,
                accionesTotales);
    }

    @Transactional
    public void crearSimulada(PuntoMedicion punto) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        BigDecimal cloro = valorCloroSimulado(random);
        Medicion medicion = new Medicion(
                punto.getId(),
                0L,
                cloro,
                decimal(random.nextDouble(6.5, 8.6), 2),
                decimal(random.nextDouble(15, 26), 2),
                decimal(random.nextDouble(0, 5.001), 3),
                LocalDateTime.now(),
                calcularEstado(cloro),
                "Medición simulada automáticamente",
                null,
                null);
        guardarConAlerta(medicion);
    }

    private Medicion guardarConAlerta(Medicion medicion) {
        Medicion guardada = mediciones.save(medicion);
        if (guardada.getEstado() != EstadoMedicion.NORMAL) {
            String tipo = guardada.getCloroLibre().compareTo(new BigDecimal("3.00")) < 0
                    ? "CLORO_INSUFICIENTE" : "CLORO_EXCESIVO";
            alertasRemotas.registrar(new CrearAlertaRequest(
                    guardada.getId(),
                    guardada.getPuntoId(),
                    guardada.getRegistradoPorUserId(),
                    guardada.getEstado(),
                    tipo,
                    guardada.getFechaHora()));
        }
        return guardada;
    }

    private CatalogoAlcance cargarAlcance(Jwt jwt, Long granjaId, Long puntoId) {
        List<PuntoCatalogoResponse> puntosCatalogo = alcance.catalogo(jwt);
        Set<Long> permitidos = new HashSet<>(alcance.permitidos(jwt, puntosCatalogo));
        if (granjaId != null) {
            Set<Long> deGranja = puntosCatalogo.stream()
                    .filter(punto -> punto.granjaId().equals(granjaId))
                    .map(PuntoCatalogoResponse::id)
                    .collect(java.util.stream.Collectors.toSet());
            permitidos.retainAll(deGranja);
        }
        if (puntoId != null) {
            permitidos.retainAll(puntosCatalogo.stream()
                    .filter(punto -> punto.id().equals(puntoId))
                    .map(PuntoCatalogoResponse::id)
                    .collect(java.util.stream.Collectors.toSet()));
        }
        return new CatalogoAlcance(puntosCatalogo, permitidos);
    }

    private void validarPuntoAsignado(Long puntoId, Jwt jwt) {
        List<PuntoCatalogoResponse> puntosCatalogo = alcance.catalogo(jwt);
        if (puntosCatalogo.stream().noneMatch(punto -> punto.id().equals(puntoId))) {
            throw new RecursoNoEncontradoException("Punto de medición no encontrado");
        }
        if (!alcance.permitidos(jwt, puntosCatalogo).contains(puntoId)) {
            throw new AccessDeniedException("No tienes asignado este punto de medición");
        }
    }

    private List<ReportePuntoResponse> compararPorPunto(
            List<Medicion> datos, List<PuntoCatalogoResponse> puntosCatalogo) {
        Map<Long, List<Medicion>> agrupadas = datos.stream()
                .collect(java.util.stream.Collectors.groupingBy(Medicion::getPuntoId));
        Map<Long, PuntoCatalogoResponse> catalogo = new HashMap<>();
        puntosCatalogo.stream().filter(punto -> agrupadas.containsKey(punto.id()))
                .forEach(punto -> catalogo.put(punto.id(), punto));
        List<ReportePuntoResponse> resultado = new ArrayList<>();
        agrupadas.forEach((puntoId, medicionesPunto) -> {
            PuntoCatalogoResponse punto = catalogo.get(puntoId);
            BigDecimal suma = medicionesPunto.stream().map(Medicion::getCloroLibre)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal min = medicionesPunto.stream().map(Medicion::getCloroLibre)
                    .min(Comparator.naturalOrder()).orElseThrow();
            BigDecimal max = medicionesPunto.stream().map(Medicion::getCloroLibre)
                    .max(Comparator.naturalOrder()).orElseThrow();
            resultado.add(new ReportePuntoResponse(
                    puntoId,
                    punto == null ? "Punto " + puntoId : punto.codigo(),
                    punto == null ? null : punto.granjaId(),
                    punto == null ? "Sin catálogo" : punto.granja(),
                    medicionesPunto.size(),
                    promedio(suma, medicionesPunto.size(), 2),
                    min,
                    max));
        });
        resultado.sort(Comparator.comparing(ReportePuntoResponse::puntoId));
        return resultado;
    }

    private ReporteMedicionesResponse reporteVacio(
            LocalDateTime fechaDesde, LocalDateTime fechaHasta, Long granjaId, Long puntoId) {
        return new ReporteMedicionesResponse(
                fechaDesde, fechaHasta, granjaId, puntoId, 0,
                BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2),
                BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(3),
                Map.of("NORMAL", 0L, "ADVERTENCIA", 0L, "CRITICO", 0L),
                List.of(), 0, 0, 0);
    }

    private BigDecimal valorCloroSimulado(ThreadLocalRandom random) {
        int categoria = random.nextInt(100);
        if (categoria < 70) return decimal(random.nextDouble(3, 5.001), 2);
        if (categoria < 90) {
            return random.nextBoolean()
                    ? decimal(random.nextDouble(2, 3), 2)
                    : decimal(random.nextDouble(5.01, 6.001), 2);
        }
        return random.nextBoolean()
                ? decimal(random.nextDouble(0.5, 2), 2)
                : decimal(random.nextDouble(6.01, 8.001), 2);
    }

    private BigDecimal decimal(double valor, int escala) {
        return BigDecimal.valueOf(valor).setScale(escala, RoundingMode.HALF_UP);
    }

    private BigDecimal promedio(BigDecimal suma, long cantidad, int escala) {
        if (cantidad == 0) return BigDecimal.ZERO.setScale(escala);
        return suma.divide(BigDecimal.valueOf(cantidad), escala, RoundingMode.HALF_UP);
    }

    private EstadoMedicion calcularEstado(BigDecimal cloro) {
        if (cloro.compareTo(new BigDecimal("2.00")) < 0 || cloro.compareTo(new BigDecimal("6.00")) > 0) {
            return EstadoMedicion.CRITICO;
        }
        if (cloro.compareTo(new BigDecimal("3.00")) < 0 || cloro.compareTo(new BigDecimal("5.00")) > 0) {
            return EstadoMedicion.ADVERTENCIA;
        }
        return EstadoMedicion.NORMAL;
    }

    private record CatalogoAlcance(List<PuntoCatalogoResponse> puntos, Set<Long> permitidos) {
    }

}
