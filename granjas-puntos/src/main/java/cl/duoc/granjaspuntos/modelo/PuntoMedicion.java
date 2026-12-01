package cl.duoc.granjaspuntos.modelo;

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

    @Column(nullable = false, unique = true, length = 30)
    private String codigo;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 80)
    private String galpon;

    @Column(nullable = false, length = 40)
    private String tipo;

    protected PuntoMedicion() {
    }

    public PuntoMedicion(Granja granja, String codigo, String nombre, String galpon, String tipo) {
        this.granja = granja;
        this.codigo = codigo;
        this.nombre = nombre;
        this.galpon = galpon;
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

    public String getNombre() {
        return nombre;
    }

    public String getGalpon() {
        return galpon;
    }

    public String getTipo() {
        return tipo;
    }

    public void setGranja(Granja granja) {
        this.granja = granja;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public void setGalpon(String galpon) {
        this.galpon = galpon;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }
}
