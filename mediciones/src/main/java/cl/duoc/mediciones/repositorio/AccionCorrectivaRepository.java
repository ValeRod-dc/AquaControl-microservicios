package cl.duoc.mediciones.repositorio;

import java.util.List;
import java.util.Collection;

import cl.duoc.mediciones.modelo.AccionCorrectiva;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccionCorrectivaRepository extends JpaRepository<AccionCorrectiva, Long> {
    List<AccionCorrectiva> findAllByAlertaIdOrderByRegistradaEnAsc(Long alertaId);
    boolean existsByAlertaId(Long alertaId);
    List<AccionCorrectiva> findAllByAlertaIdIn(Collection<Long> alertaIds);
}
