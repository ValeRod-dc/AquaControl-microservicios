package cl.duoc.usuariosacceso.modelo;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(nullable = false, unique = true, length = 254)
    private String correo;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "rol_id", nullable = false)
    private Rol rol;

    @Column(nullable = false)
    private boolean activo = true;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @UpdateTimestamp
    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    @ElementCollection
    @CollectionTable(name = "usuario_granjas", joinColumns = @JoinColumn(name = "usuario_id"))
    @Column(name = "granja_id", nullable = false)
    private Set<Long> granjaIds = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "usuario_puntos", joinColumns = @JoinColumn(name = "usuario_id"))
    @Column(name = "punto_id", nullable = false)
    private Set<Long> puntoIds = new HashSet<>();

    protected Usuario() {
    }

    public Usuario(String nombre, String correo, String passwordHash, Rol rol, Set<Long> granjaIds) {
        this(nombre, correo, passwordHash, rol, granjaIds, Set.of());
    }

    public Usuario(String nombre, String correo, String passwordHash, Rol rol,
            Set<Long> granjaIds, Set<Long> puntoIds) {
        this.nombre = nombre;
        this.correo = correo;
        this.passwordHash = passwordHash;
        this.rol = rol;
        this.granjaIds = new HashSet<>(granjaIds);
        this.puntoIds = new HashSet<>(puntoIds);
        this.activo = true;
    }

    public void actualizar(String nombre, String correo, Rol rol, boolean activo,
            Set<Long> granjaIds, Set<Long> puntoIds) {
        this.nombre = nombre;
        this.correo = correo;
        this.rol = rol;
        this.activo = activo;
        this.granjaIds.clear();
        this.granjaIds.addAll(granjaIds);
        this.puntoIds.clear();
        this.puntoIds.addAll(puntoIds);
    }

    public void actualizarPerfil(String nombre, String correo) {
        this.nombre = nombre;
        this.correo = correo;
    }

    public void cambiarPassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void desactivar() {
        this.activo = false;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCorreo() {
        return correo;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Rol getRol() {
        return rol;
    }

    public boolean isActivo() {
        return activo;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }

    public Instant getActualizadoEn() {
        return actualizadoEn;
    }

    public Set<Long> getGranjaIds() {
        return Set.copyOf(granjaIds);
    }

    public Set<Long> getPuntoIds() {
        return Set.copyOf(puntoIds);
    }
}
