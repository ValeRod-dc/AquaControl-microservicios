package cl.duoc.granjaspuntos.repositorio;

import java.util.Optional;

import cl.duoc.granjaspuntos.modelo.Granja;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GranjaRepository extends JpaRepository<Granja, Long> {

    Optional<Granja> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);
}
