package cl.duoc.granjaspuntos.controlador;

import java.util.List;

import cl.duoc.granjaspuntos.dto.GranjaRequest;
import cl.duoc.granjaspuntos.dto.GranjaResponse;
import cl.duoc.granjaspuntos.dto.PuntoMedicionResponse;
import cl.duoc.granjaspuntos.servicio.GranjaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/granjas")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasAnyAuthority('ROLE_OPERARIO', 'ROLE_SUPERVISOR', 'ROLE_JEFATURA')")
public class GranjaController {

    private final GranjaService granjas;

    public GranjaController(GranjaService granjas) {
        this.granjas = granjas;
    }

    @GetMapping
    @Operation(summary = "Listar todas las granjas")
    public List<GranjaResponse> listar() {
        return granjas.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar una granja por su id")
    public GranjaResponse obtener(
            @Parameter(description = "Identificador de la granja", example = "1")
            @PathVariable @Positive Long id) {
        return granjas.obtener(id);
    }

    @GetMapping("/{id}/puntos")
    @Operation(summary = "Listar los puntos de medición de una granja")
    public List<PuntoMedicionResponse> puntos(
            @Parameter(description = "Identificador de la granja", example = "1")
            @PathVariable @Positive Long id) {
        return granjas.puntosDeGranja(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('ROLE_SUPERVISOR', 'ROLE_JEFATURA')")
    @Operation(summary = "Crear una granja (Supervisor o Jefatura)")
    public GranjaResponse crear(@Valid @RequestBody GranjaRequest solicitud) {
        return granjas.crear(solicitud);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPERVISOR', 'ROLE_JEFATURA')")
    @Operation(summary = "Actualizar una granja (Supervisor o Jefatura)")
    public GranjaResponse actualizar(
            @Parameter(description = "Identificador de la granja", example = "1")
            @PathVariable @Positive Long id, @Valid @RequestBody GranjaRequest solicitud) {
        return granjas.actualizar(id, solicitud);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_SUPERVISOR', 'ROLE_JEFATURA')")
    @Operation(summary = "Eliminar una granja sin puntos asociados (Supervisor o Jefatura)")
    public ResponseEntity<Void> eliminar(
            @Parameter(description = "Identificador de la granja", example = "1")
            @PathVariable @Positive Long id) {
        granjas.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
