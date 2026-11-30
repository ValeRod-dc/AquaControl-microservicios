package cl.duoc.usuariosacceso.repositorio;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.duoc.usuariosacceso.modelo.Rol;

public interface RolRepository extends JpaRepository<Rol, Short> {
    Optional<Rol> findByCodigo(String codigo);
}
