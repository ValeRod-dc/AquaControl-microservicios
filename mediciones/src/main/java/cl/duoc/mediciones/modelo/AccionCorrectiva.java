package cl.duoc.mediciones.modelo;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "acciones_correctivas")
public class AccionCorrectiva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alerta_id", nullable = false)
    private Alerta alerta;

    @Column(name = "medicion_id", nullable = false)
    private Long medicionId;

    @Column(name = "responsable_user_id", nullable = false)
    private Long responsableUserId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String descripcion;

    @CreationTimestamp
    @Column(name = "registrada_en", nullable = false, updatable = false)
    private LocalDateTime registradaEn;

    protected AccionCorrectiva() {
    }

    public AccionCorrectiva(Alerta alerta, Long responsableUserId, String descripcion) {
        this.alerta = alerta;
        this.medicionId = alerta.getMedicionId();
        this.responsableUserId = responsableUserId;
        this.descripcion = descripcion;
    }

    public Long getId() { return id; }
    public Long getMedicionId() { return medicionId; }
    public Long getResponsableUserId() { return responsableUserId; }
    public String getDescripcion() { return descripcion; }
    public LocalDateTime getRegistradaEn() { return registradaEn; }
}
