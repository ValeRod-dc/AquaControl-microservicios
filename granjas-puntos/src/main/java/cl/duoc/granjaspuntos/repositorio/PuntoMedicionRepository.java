package cl.duoc.granjaspuntos.repositorio;

import java.util.List;
import java.util.Optional;

import cl.duoc.granjaspuntos.modelo.PuntoMedicion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PuntoMedicionRepository extends JpaRepository<PuntoMedicion, Long> {

    List<PuntoMedicion> findByGranjaIdOrderByCodigo(Long granjaId);

    List<PuntoMedicion> findAllByOrderByCodigo();

    Optional<PuntoMedicion> findByIdAndGranjaId(Long id, Long granjaId);

    boolean existsByGranjaId(Long granjaId);

    long countByGranjaId(Long granjaId);

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);
}
