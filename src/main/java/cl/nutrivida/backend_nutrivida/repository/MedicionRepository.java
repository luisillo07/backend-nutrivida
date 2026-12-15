package cl.nutrivida.backend_nutrivida.repository;

import cl.nutrivida.backend_nutrivida.model.Medicion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MedicionRepository extends JpaRepository<Medicion, Long> {
    List<Medicion> findByAsignacion_IdOrderByFechaAscIdAsc(Long asignacion);
}
