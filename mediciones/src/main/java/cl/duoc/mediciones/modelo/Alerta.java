package cl.duoc.mediciones.modelo;

import java.time.Instant;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "alertas")
public class Alerta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "medicion_id", nullable = false)
    private Long medicionId;

    @Column(name = "punto_id", nullable = false)
    private Long puntoId;

    @Column(name = "registrada_por_user_id", nullable = false)
    private Long registradaPorUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private EstadoMedicion severidad;

    @Column(nullable = false, length = 32)
    private String tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private EstadoAlerta estado = EstadoAlerta.ABIERTA;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(name = "cerrada_en")
    private Instant cerradaEn;

    @Column(name = "cerrada_por_user_id")
    private Long cerradaPorUserId;

    @Column(name = "medicion_verificacion_id")
    private Long medicionVerificacionId;

    protected Alerta() {
    }

    public Alerta(
            Long medicionId,
            Long puntoId,
            Long registradaPorUserId,
            EstadoMedicion severidad,
            String tipo,
            LocalDateTime fechaHora) {
        this.medicionId = medicionId;
        this.puntoId = puntoId;
        this.registradaPorUserId = registradaPorUserId;
        this.severidad = severidad;
        this.tipo = tipo;
        this.fechaHora = fechaHora;
    }

    public void iniciarAtencion() {
        if (estado == EstadoAlerta.ABIERTA) estado = EstadoAlerta.EN_PROCESO;
    }

    public void cerrar(Long usuarioId, Long medicionId) {
        estado = EstadoAlerta.CERRADA;
        cerradaEn = Instant.now();
        cerradaPorUserId = usuarioId;
        medicionVerificacionId = medicionId;
    }

    public Long getId() { return id; }
    public Long getMedicionId() { return medicionId; }
    public Long getPuntoId() { return puntoId; }
    public Long getRegistradaPorUserId() { return registradaPorUserId; }
    public EstadoMedicion getSeveridad() { return severidad; }
    public String getTipo() { return tipo; }
    public EstadoAlerta getEstado() { return estado; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public Instant getCerradaEn() { return cerradaEn; }
    public Long getCerradaPorUserId() { return cerradaPorUserId; }
    public Long getMedicionVerificacionId() { return medicionVerificacionId; }
}
