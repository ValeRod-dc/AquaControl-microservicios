package cl.duoc.mediciones.controlador;

import java.util.List;

import cl.duoc.mediciones.dto.GranjaResponse;
import cl.duoc.mediciones.dto.PuntoMedicionResponse;
import cl.duoc.mediciones.servicio.CatalogoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/catalogo")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasAnyAuthority('ROLE_OPERARIO', 'ROLE_SUPERVISOR', 'ROLE_JEFATURA')")
public class CatalogoController {

    private final CatalogoService catalogo;

    public CatalogoController(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping("/granjas")
    @Operation(summary = "Listar granjas visibles para el usuario autenticado")
    public List<GranjaResponse> granjas(@AuthenticationPrincipal Jwt jwt) {
        return catalogo.granjas(jwt);
    }

    @GetMapping("/puntos")
    @Operation(summary = "Listar puntos visibles para el usuario autenticado")
    public List<PuntoMedicionResponse> puntos(
            @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "Filtrar por identificador de granja", example = "1")
            @RequestParam(required = false) @Positive Long granjaId) {
        return catalogo.puntos(jwt, granjaId);
    }
}
