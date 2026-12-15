package cl.nutrivida.backend_nutrivida.repository;

import cl.nutrivida.backend_nutrivida.model.PlanAlimenticio;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PlanAlimenticioRepository extends JpaRepository<PlanAlimenticio, Long> {
    List<PlanAlimenticio> findByAsignacion_IdOrderByFechaInicioDescIdDesc(Long asignacion);
    Optional<PlanAlimenticio> findByIdAndAsignacion_Id(Long id, Long asignacion);
}
