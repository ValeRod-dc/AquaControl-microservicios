package cl.duoc.granjaspuntos.controlador;

import java.util.List;

import cl.duoc.granjaspuntos.dto.PuntoMedicionRequest;
import cl.duoc.granjaspuntos.dto.PuntoMedicionResponse;
import cl.duoc.granjaspuntos.servicio.PuntoMedicionService;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/puntos")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasAnyAuthority('ROLE_OPERARIO', 'ROLE_SUPERVISOR', 'ROLE_JEFATURA')")
public class PuntoMedicionController {

    private final PuntoMedicionService puntos;

    public PuntoMedicionController(PuntoMedicionService puntos) {
        this.puntos = puntos;
    }

    @GetMapping
    @Operation(summary = "Listar puntos de medición, con filtro opcional por granja")
    public List<PuntoMedicionResponse> listar(
            @Parameter(description = "Filtrar por identificador de granja", example = "1")
            @RequestParam(required = false) @Positive Long granjaId) {
        return puntos.listar(granjaId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un punto de medición por su id")
    public PuntoMedicionResponse obtener(
            @Parameter(description = "Identificador del punto de medición", example = "1")
            @PathVariable @Positive Long id) {
        return puntos.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('ROLE_SUPERVISOR', 'ROLE_JEFATURA')")
    @Operation(summary = "Crear un punto de medición (Supervisor o Jefatura)")
    public PuntoMedicionResponse crear(@Valid @RequestBody PuntoMedicionRequest solicitud) {
        return puntos.crear(solicitud);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPERVISOR', 'ROLE_JEFATURA')")
    @Operation(summary = "Actualizar un punto de medición (Supervisor o Jefatura)")
    public PuntoMedicionResponse actualizar(
            @Parameter(description = "Identificador del punto de medición", example = "1")
            @PathVariable @Positive Long id, @Valid @RequestBody PuntoMedicionRequest solicitud) {
        return puntos.actualizar(id, solicitud);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPERVISOR', 'ROLE_JEFATURA')")
    @Operation(summary = "Eliminar un punto de medición (Supervisor o Jefatura)")
    public ResponseEntity<Void> eliminar(
            @Parameter(description = "Identificador del punto de medición", example = "1")
            @PathVariable @Positive Long id) {
        puntos.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
