package cl.nutrivida.backend_nutrivida.repository;

import cl.nutrivida.backend_nutrivida.model.Nutricionista;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface NutricionistaRepository extends JpaRepository<Nutricionista, Long> {
    List<Nutricionista> findByActivoOrderByIdAsc(Character activo);
    List<Nutricionista> findAllByOrderByIdAsc();
    Optional<Nutricionista> findByCodigo(String codigo);
    boolean existsByCodigoAndIdNot(String codigo, Long id);
}
