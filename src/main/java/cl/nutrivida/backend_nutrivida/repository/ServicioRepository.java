package cl.nutrivida.backend_nutrivida.repository;

import cl.nutrivida.backend_nutrivida.model.Servicio;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ServicioRepository extends JpaRepository<Servicio, Long> {
    boolean existsByCategoria_IdAndActivo(Long categoria, Character activo);
    List<Servicio> findByActivoOrderByIdAsc(Character activo);
    List<Servicio> findAllByOrderByIdAsc();
    boolean existsByCodigoAndIdNot(String codigo, Long id);
}
