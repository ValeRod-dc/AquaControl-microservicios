package cl.duoc.alertas.repositorio;

import java.util.Collection;
import java.util.List;

import cl.duoc.alertas.modelo.Alerta;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertaRepository extends JpaRepository<Alerta, Long> {
    List<Alerta> findAllByPuntoIdIn(Collection<Long> puntoIds);
    java.util.Optional<Alerta> findByMedicionId(Long medicionId);
}
