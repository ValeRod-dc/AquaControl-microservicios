package cl.duoc.mediciones.repositorio;

import java.util.Collection;
import java.util.List;

import cl.duoc.mediciones.modelo.PuntoMedicion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PuntoMedicionRepository extends JpaRepository<PuntoMedicion, Long> {

    List<PuntoMedicion> findAllByGranjaIdIn(Collection<Long> granjaIds);
}
