package cl.duoc.mediciones.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.duoc.mediciones.modelo.MedicionCorreccion;

public interface MedicionCorreccionRepository extends JpaRepository<MedicionCorreccion, Long> {

    List<MedicionCorreccion> findAllByMedicion_IdOrderByCorregidoEnAscIdAsc(Long medicionId);
}
