package cl.duoc.mediciones.modelo;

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
@Table(name = "puntos_medicion")
public class PuntoMedicion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "granja_id", nullable = false)
    private Granja granja;

    @Column(nullable = false, length = 30)
    private String codigo;

    @Column(nullable = false, length = 80)
    private String galpon;

    @Column(nullable = false, length = 160)
    private String ubicacion;

    @Column(nullable = false, length = 40)
    private String tipo;

    protected PuntoMedicion() {
    }

    public PuntoMedicion(Granja granja, String codigo, String galpon, String ubicacion, String tipo) {
        this.granja = granja;
        this.codigo = codigo;
        this.galpon = galpon;
        this.ubicacion = ubicacion;
        this.tipo = tipo;
    }

    public Long getId() {
        return id;
    }

    public Granja getGranja() {
        return granja;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getGalpon() {
        return galpon;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public String getTipo() {
        return tipo;
    }
}
