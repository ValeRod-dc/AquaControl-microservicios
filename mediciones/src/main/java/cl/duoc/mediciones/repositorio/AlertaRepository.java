package cl.duoc.mediciones.repositorio;

import java.util.Collection;
import java.util.List;

import cl.duoc.mediciones.modelo.Alerta;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertaRepository extends JpaRepository<Alerta, Long> {
    List<Alerta> findAllByPuntoIdIn(Collection<Long> puntoIds);
}
