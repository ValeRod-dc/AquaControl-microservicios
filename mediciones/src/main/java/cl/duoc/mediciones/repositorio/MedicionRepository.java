package cl.duoc.mediciones.repositorio;

import java.time.LocalDateTime;
import java.util.Collection;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

import cl.duoc.mediciones.modelo.EstadoMedicion;
import cl.duoc.mediciones.modelo.Medicion;

public interface MedicionRepository extends JpaRepository<Medicion, Long> {

    Optional<Medicion> findByClientRequestId(String clientRequestId);

    @Query("""
            select m from Medicion m
            where m.puntoId in :puntosPermitidos
              and (:puntoId is null or m.puntoId = :puntoId)
              and (:estado is null or m.estado = :estado)
              and (:fechaDesde is null or m.fechaHora >= :fechaDesde)
              and (:fechaHasta is null or m.fechaHora <= :fechaHasta)
            """)
    Page<Medicion> buscar(
            @Param("puntosPermitidos") Collection<Long> puntosPermitidos,
            @Param("puntoId") Long puntoId,
            @Param("estado") EstadoMedicion estado,
            @Param("fechaDesde") LocalDateTime fechaDesde,
            @Param("fechaHasta") LocalDateTime fechaHasta,
            Pageable pageable);
}
