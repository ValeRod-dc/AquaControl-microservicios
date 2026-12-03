package cl.duoc.mediciones.controlador;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import cl.duoc.mediciones.dto.CrearMedicionRequest;
import cl.duoc.mediciones.dto.ActualizarMedicionRequest;
import cl.duoc.mediciones.dto.HistorialCorreccionResponse;
import cl.duoc.mediciones.dto.MedicionResponse;
import cl.duoc.mediciones.dto.PaginaMedicionesResponse;
import cl.duoc.mediciones.dto.ReporteMedicionesResponse;
import cl.duoc.mediciones.servicio.EvidenciaService;
import cl.duoc.mediciones.modelo.EstadoMedicion;
import cl.duoc.mediciones.servicio.MedicionService;
import cl.duoc.mediciones.servicio.ReporteExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ContentDisposition;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

@Validated
@RestController
@RequestMapping("/api/v1/mediciones")
@SecurityRequirement(name = "bearerAuth")
public class MedicionController {

    private final MedicionService mediciones;
    private final EvidenciaService evidencias;
    private final ReporteExportService exportaciones;

    public MedicionController(
            MedicionService mediciones,
            EvidenciaService evidencias,
            ReporteExportService exportaciones) {
        this.mediciones = mediciones;
        this.evidencias = evidencias;
        this.exportaciones = exportaciones;
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_OPERARIO', 'ROLE_SUPERVISOR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar medición; el usuario se obtiene del JWT")
    public MedicionResponse crear(
            @Valid @RequestBody CrearMedicionRequest solicitud,
            @AuthenticationPrincipal Jwt jwt) {
        return mediciones.crear(solicitud, jwt);
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_OPERARIO', 'ROLE_SUPERVISOR', 'ROLE_JEFATURA')")
    @Operation(summary = "Listar mediciones; el operario solo ve las propias")
    public PaginaMedicionesResponse listar(
            @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "Filtrar por ID de punto", example = "1")
            @RequestParam(required = false) @Positive Long puntoId,
            @Parameter(description = "Filtrar por ID de granja", example = "1")
            @RequestParam(required = false) @Positive Long granjaId,
            @Parameter(description = "Filtrar por estado", example = "ADVERTENCIA")
            @RequestParam(required = false) EstadoMedicion estado,
            @Parameter(description = "Fecha/hora mínima ISO local", example = "2026-11-01T00:00:00")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaDesde,
            @Parameter(description = "Fecha/hora máxima ISO local", example = "2026-11-30T23:59:59")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaHasta,
            @Parameter(description = "Número de página (base cero)", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int pagina,
            @Parameter(description = "Cantidad máxima de resultados por página", example = "20")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamano) {
        return mediciones.listar(jwt, puntoId, granjaId, estado, fechaDesde, fechaHasta, pagina, tamano);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_OPERARIO', 'ROLE_SUPERVISOR', 'ROLE_JEFATURA')")
    @Operation(summary = "Consultar medición por ID; el operario solo puede consultar las propias")
    public MedicionResponse buscar(
            @Parameter(description = "Identificador de la medición", example = "42")
            @PathVariable @Positive Long id, @AuthenticationPrincipal Jwt jwt) {
        return mediciones.buscar(id, jwt);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_SUPERVISOR')")
    @Operation(summary = "Corregir los valores de una medición; solo supervisores")
    public MedicionResponse actualizar(
            @Parameter(description = "Identificador de la medición", example = "42")
            @PathVariable @Positive Long id,
            @Valid @RequestBody ActualizarMedicionRequest solicitud,
            @AuthenticationPrincipal Jwt jwt) {
        return mediciones.actualizar(id, solicitud, jwt);
    }

    @GetMapping("/{id}/historial-correcciones")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPERVISOR', 'ROLE_JEFATURA')")
    @Operation(summary = "Consultar el historial de correcciones de una medición")
    public List<HistorialCorreccionResponse> historialCorrecciones(
            @Parameter(description = "Identificador de la medición", example = "42")
            @PathVariable @Positive Long id,
            @AuthenticationPrincipal Jwt jwt) {
        return mediciones.historialCorrecciones(id, jwt);
    }

    @PostMapping(value = "/{id}/evidencia", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyAuthority('ROLE_OPERARIO', 'ROLE_SUPERVISOR')")
    @Operation(summary = "Subir evidencia fotográfica JPG, PNG o WEBP")
    public ResponseEntity<Map<String, String>> subirEvidencia(
            @Parameter(description = "Identificador de la medición", example = "42")
            @PathVariable @Positive Long id,
            @RequestPart("archivo") MultipartFile archivo,
            @AuthenticationPrincipal Jwt jwt) {
        String uri = evidencias.subir(id, archivo, jwt);
        return ResponseEntity.ok(Map.of("evidenciaUri", uri));
    }

    @GetMapping("/{id}/evidencia")
    @PreAuthorize("hasAnyAuthority('ROLE_OPERARIO', 'ROLE_SUPERVISOR', 'ROLE_JEFATURA')")
    @Operation(summary = "Descargar evidencia fotográfica de una medición")
    public ResponseEntity<Resource> descargarEvidencia(
            @Parameter(description = "Identificador de la medición", example = "42")
            @PathVariable @Positive Long id,
            @AuthenticationPrincipal Jwt jwt) {
        Resource archivo = evidencias.descargar(id, jwt);
        return ResponseEntity.ok()
                .contentType(evidencias.tipoContenido(archivo))
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                .body(archivo);
    }

    @GetMapping("/reporte")
    @PreAuthorize("hasAuthority('ROLE_JEFATURA')")
    @Operation(summary = "Generar reporte agregado de mediciones")
    public ReporteMedicionesResponse reporte(
            @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "Filtrar por ID de granja", example = "1")
            @RequestParam(required = false) @Positive Long granjaId,
            @Parameter(description = "Filtrar por ID de punto", example = "1")
            @RequestParam(required = false) @Positive Long puntoId,
            @Parameter(description = "Fecha/hora mínima ISO local", example = "2026-11-01T00:00:00")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaDesde,
            @Parameter(description = "Fecha/hora máxima ISO local", example = "2026-11-30T23:59:59")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaHasta) {
        return mediciones.reportar(jwt, granjaId, puntoId, fechaDesde, fechaHasta);
    }

    @GetMapping("/reporte/pdf")
    @PreAuthorize("hasAuthority('ROLE_JEFATURA')")
    @Operation(summary = "Exportar reporte de mediciones a PDF")
    public ResponseEntity<byte[]> reportePdf(
            @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "Filtrar por identificador de granja", example = "1")
            @RequestParam(required = false) @Positive Long granjaId,
            @Parameter(description = "Filtrar por identificador de punto", example = "1")
            @RequestParam(required = false) @Positive Long puntoId,
            @Parameter(description = "Filtrar desde esta fecha y hora local", example = "2026-11-01T00:00:00")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaDesde,
            @Parameter(description = "Filtrar hasta esta fecha y hora local", example = "2026-11-30T23:59:59")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaHasta) throws java.io.IOException {
        byte[] archivo = exportaciones.generarPdf(
                mediciones.reportar(jwt, granjaId, puntoId, fechaDesde, fechaHasta));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("reporte-mediciones.pdf").build().toString())
                .body(archivo);
    }

    @GetMapping("/reporte/excel")
    @PreAuthorize("hasAuthority('ROLE_JEFATURA')")
    @Operation(summary = "Exportar reporte de mediciones a Excel")
    public ResponseEntity<byte[]> reporteExcel(
            @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "Filtrar por identificador de granja", example = "1")
            @RequestParam(required = false) @Positive Long granjaId,
            @Parameter(description = "Filtrar por identificador de punto", example = "1")
            @RequestParam(required = false) @Positive Long puntoId,
            @Parameter(description = "Filtrar desde esta fecha y hora local", example = "2026-11-01T00:00:00")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaDesde,
            @Parameter(description = "Filtrar hasta esta fecha y hora local", example = "2026-11-30T23:59:59")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaHasta) throws java.io.IOException {
        byte[] archivo = exportaciones.generarExcel(
                mediciones.reportar(jwt, granjaId, puntoId, fechaDesde, fechaHasta));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("reporte-mediciones.xlsx").build().toString())
                .body(archivo);
    }
}
