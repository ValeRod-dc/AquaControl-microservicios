package cl.duoc.alertas.repositorio;

import java.util.List;

import cl.duoc.alertas.modelo.AccionCorrectiva;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccionCorrectivaRepository extends JpaRepository<AccionCorrectiva, Long> {
    List<AccionCorrectiva> findAllByAlertaIdOrderByRegistradaEnAsc(Long alertaId);
    boolean existsByAlertaId(Long alertaId);
}
