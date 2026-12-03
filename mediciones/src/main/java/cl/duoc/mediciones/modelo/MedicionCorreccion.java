package cl.duoc.mediciones.modelo;

import java.math.BigDecimal;
import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "medicion_correcciones")
public class MedicionCorreccion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicion_id", nullable = false)
    private Medicion medicion;

    @Column(name = "corregido_por_user_id", nullable = false)
    private Long corregidoPorUserId;

    @CreationTimestamp
    @Column(name = "corregido_en", nullable = false, updatable = false)
    private Instant corregidoEn;

    @Column(name = "cloro_libre_anterior", nullable = false, precision = 8, scale = 2)
    private BigDecimal cloroLibreAnterior;

    @Column(name = "cloro_libre_nuevo", nullable = false, precision = 8, scale = 2)
    private BigDecimal cloroLibreNuevo;

    @Column(name = "ph_anterior", nullable = false, precision = 5, scale = 2)
    private BigDecimal phAnterior;

    @Column(name = "ph_nuevo", nullable = false, precision = 5, scale = 2)
    private BigDecimal phNuevo;

    @Column(name = "temperatura_anterior", precision = 6, scale = 2)
    private BigDecimal temperaturaAnterior;

    @Column(name = "temperatura_nueva", precision = 6, scale = 2)
    private BigDecimal temperaturaNueva;

    @Column(name = "turbidez_anterior", precision = 8, scale = 3)
    private BigDecimal turbidezAnterior;

    @Column(name = "turbidez_nueva", precision = 8, scale = 3)
    private BigDecimal turbidezNueva;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_anterior", nullable = false, length = 16)
    private EstadoMedicion estadoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_nuevo", nullable = false, length = 16)
    private EstadoMedicion estadoNuevo;

    @Column(name = "observaciones_anteriores", nullable = false, columnDefinition = "TEXT")
    private String observacionesAnteriores;

    @Column(name = "observaciones_nuevas", nullable = false, columnDefinition = "TEXT")
    private String observacionesNuevas;

    protected MedicionCorreccion() {
    }

    public MedicionCorreccion(
            Medicion medicion,
            Long corregidoPorUserId,
            BigDecimal cloroLibreNuevo,
            BigDecimal phNuevo,
            BigDecimal temperaturaNueva,
            BigDecimal turbidezNueva,
            String observacionesNuevas,
            EstadoMedicion estadoNuevo) {
        this.medicion = medicion;
        this.corregidoPorUserId = corregidoPorUserId;
        this.cloroLibreAnterior = medicion.getCloroLibre();
        this.cloroLibreNuevo = cloroLibreNuevo;
        this.phAnterior = medicion.getPh();
        this.phNuevo = phNuevo;
        this.temperaturaAnterior = medicion.getTemperatura();
        this.temperaturaNueva = temperaturaNueva;
        this.turbidezAnterior = medicion.getTurbidez();
        this.turbidezNueva = turbidezNueva;
        this.estadoAnterior = medicion.getEstado();
        this.estadoNuevo = estadoNuevo;
        this.observacionesAnteriores = medicion.getObservaciones();
        this.observacionesNuevas = observacionesNuevas;
    }

    public Long getId() {
        return id;
    }

    public Medicion getMedicion() {
        return medicion;
    }

    public Long getCorregidoPorUserId() {
        return corregidoPorUserId;
    }

    public Instant getCorregidoEn() {
        return corregidoEn;
    }

    public BigDecimal getCloroLibreAnterior() {
        return cloroLibreAnterior;
    }

    public BigDecimal getCloroLibreNuevo() {
        return cloroLibreNuevo;
    }

    public BigDecimal getPhAnterior() {
        return phAnterior;
    }

    public BigDecimal getPhNuevo() {
        return phNuevo;
    }

    public BigDecimal getTemperaturaAnterior() {
        return temperaturaAnterior;
    }

    public BigDecimal getTemperaturaNueva() {
        return temperaturaNueva;
    }

    public BigDecimal getTurbidezAnterior() {
        return turbidezAnterior;
    }

    public BigDecimal getTurbidezNueva() {
        return turbidezNueva;
    }

    public EstadoMedicion getEstadoAnterior() {
        return estadoAnterior;
    }

    public EstadoMedicion getEstadoNuevo() {
        return estadoNuevo;
    }

    public String getObservacionesAnteriores() {
        return observacionesAnteriores;
    }

    public String getObservacionesNuevas() {
        return observacionesNuevas;
    }
}
