package cl.duoc.usuariosacceso.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PuntoCatalogoResponse(Long id, Long granjaId) {
}
