package cl.duoc.mediciones.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AlertaCatalogoResponse(
        Long id,
        String estado,
        LocalDateTime fechaHora,
        List<AccionCorrectivaCatalogoResponse> acciones) {
}
