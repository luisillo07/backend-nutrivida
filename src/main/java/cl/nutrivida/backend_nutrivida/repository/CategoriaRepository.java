package cl.nutrivida.backend_nutrivida.repository;

import cl.nutrivida.backend_nutrivida.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
    List<Categoria> findAllByOrderByNombreAsc();
    List<Categoria> findByActivoOrderByNombreAsc(Character activo);
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
    Optional<Categoria> findByNombreIgnoreCase(String nombre);
}
