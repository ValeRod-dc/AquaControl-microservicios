package cl.duoc.mediciones.modelo;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "mediciones")
public class Medicion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "punto_id", nullable = false)
    private Long puntoId;

    @Column(name = "registrado_por_user_id", nullable = false)
    private Long registradoPorUserId;

    @Column(name = "cloro_libre", nullable = false, precision = 8, scale = 2)
    private BigDecimal cloroLibre;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal ph;

    @Column(precision = 6, scale = 2)
    private BigDecimal temperatura;

    @Column(precision = 8, scale = 3)
    private BigDecimal turbidez;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private EstadoMedicion estado;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String observaciones;

    @Column(name = "evidencia_uri", length = 2048)
    private String evidenciaUri;

    @Column(name = "client_request_id", length = 36, unique = true)
    private String clientRequestId;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    protected Medicion() {
    }

    public Medicion(
            Long puntoId,
            Long registradoPorUserId,
            BigDecimal cloroLibre,
            BigDecimal ph,
            BigDecimal temperatura,
            BigDecimal turbidez,
            LocalDateTime fechaHora,
            EstadoMedicion estado,
            String observaciones,
            String evidenciaUri,
            String clientRequestId) {
        this.puntoId = puntoId;
        this.registradoPorUserId = registradoPorUserId;
        this.cloroLibre = cloroLibre;
        this.ph = ph;
        this.temperatura = temperatura;
        this.turbidez = turbidez;
        this.fechaHora = fechaHora;
        this.estado = estado;
        this.observaciones = observaciones;
        this.evidenciaUri = evidenciaUri;
        this.clientRequestId = clientRequestId;
    }

    public Long getId() {
        return id;
    }

    public Long getPuntoId() {
        return puntoId;
    }

    public Long getRegistradoPorUserId() {
        return registradoPorUserId;
    }

    public BigDecimal getCloroLibre() {
        return cloroLibre;
    }

    public BigDecimal getPh() {
        return ph;
    }

    public BigDecimal getTemperatura() {
        return temperatura;
    }

    public BigDecimal getTurbidez() {
        return turbidez;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public EstadoMedicion getEstado() {
        return estado;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public String getEvidenciaUri() {
        return evidenciaUri;
    }

    public String getClientRequestId() {
        return clientRequestId;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }

    public void setEvidenciaUri(String evidenciaUri) {
        this.evidenciaUri = evidenciaUri;
    }

    public void corregir(
            BigDecimal cloroLibre,
            BigDecimal ph,
            BigDecimal temperatura,
            BigDecimal turbidez,
            String observaciones,
            EstadoMedicion estado) {
        this.cloroLibre = cloroLibre;
        this.ph = ph;
        this.temperatura = temperatura;
        this.turbidez = turbidez;
        this.observaciones = observaciones;
        this.estado = estado;
    }
}
