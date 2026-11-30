package cl.duoc.mediciones.dto;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import cl.duoc.mediciones.modelo.Alerta;
import cl.duoc.mediciones.modelo.EstadoAlerta;
import cl.duoc.mediciones.modelo.EstadoMedicion;

public record AlertaResponse(
        Long id,
        Long medicionId,
        Long puntoId,
        Long registradaPorUserId,
        EstadoMedicion severidad,
        String tipo,
        EstadoAlerta estado,
        LocalDateTime fechaHora,
        List<AccionCorrectivaResponse> acciones,
        Long cerradaPorUserId,
        Long medicionVerificacionId,
        Instant cerradaEn) {

    public static AlertaResponse desde(Alerta alerta, List<AccionCorrectivaResponse> acciones) {
        return new AlertaResponse(
                alerta.getId(),
                alerta.getMedicionId(),
                alerta.getPuntoId(),
                alerta.getRegistradaPorUserId(),
                alerta.getSeveridad(),
                alerta.getTipo(),
                alerta.getEstado(),
                alerta.getFechaHora(),
                acciones,
                alerta.getCerradaPorUserId(),
                alerta.getMedicionVerificacionId(),
                alerta.getCerradaEn());
    }
}
