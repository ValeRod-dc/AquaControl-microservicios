package cl.duoc.mediciones.dto;

import java.time.LocalDateTime;

import cl.duoc.mediciones.modelo.EstadoMedicion;

public record CrearAlertaRequest(
        Long medicionId,
        Long puntoId,
        Long registradaPorUserId,
        EstadoMedicion severidad,
        String tipo,
        LocalDateTime fechaHora) {
}
