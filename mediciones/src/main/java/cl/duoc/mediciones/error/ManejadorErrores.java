package cl.duoc.mediciones.error;

import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(RecursoNoEncontradoException.class)
    ResponseEntity<ApiError> noEncontrado(RecursoNoEncontradoException ex, HttpServletRequest request) {
        return responder(HttpStatus.NOT_FOUND, ex.getMessage(), Map.of(), request);
    }

    @ExceptionHandler(ConflictoOperacionException.class)
    ResponseEntity<ApiError> conflicto(ConflictoOperacionException ex, HttpServletRequest request) {
        return responder(HttpStatus.CONFLICT, ex.getMessage(), Map.of(), request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> accesoDenegado(AccessDeniedException ex, HttpServletRequest request) {
        return responder(HttpStatus.FORBIDDEN, ex.getMessage(), Map.of(), request);
    }

    @ExceptionHandler(ServicioDependenciaException.class)
    ResponseEntity<ApiError> servicioDependencia(ServicioDependenciaException ex, HttpServletRequest request) {
        return responder(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage(), Map.of(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> solicitudInvalida(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> campos = new TreeMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            campos.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return responder(HttpStatus.BAD_REQUEST, "La solicitud contiene campos inválidos", campos, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiError> restriccionInvalida(ConstraintViolationException ex, HttpServletRequest request) {
        return responder(HttpStatus.BAD_REQUEST, "La solicitud contiene datos inválidos", Map.of(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> integridad(DataIntegrityViolationException ex, HttpServletRequest request) {
        return responder(HttpStatus.CONFLICT, "La operación entra en conflicto con datos existentes", Map.of(),
                request);
    }

    private ResponseEntity<ApiError> responder(
            HttpStatus status, String mensaje, Map<String, String> campos, HttpServletRequest request) {
        return ResponseEntity.status(status)
                .body(new ApiError(Instant.now(), status.value(), mensaje, campos, request.getRequestURI()));
    }

    public record ApiError(
            @Schema(description = "Fecha y hora del error en UTC", example = "2026-11-30T13:30:00Z")
            Instant timestamp,
            @Schema(description = "Código HTTP", example = "400")
            int status,
            @Schema(description = "Descripción del error", example = "La solicitud contiene campos inválidos")
            String mensaje,
            @Schema(description = "Errores asociados a campos concretos",
                    example = "{\"cloroLibre\":\"debe ser menor o igual que 10.000\"}")
            Map<String, String> campos,
            @Schema(description = "Ruta solicitada", example = "/api/v1/mediciones")
            String ruta) {
    }
}
