package cl.nutrivida.backend_nutrivida.repository;

import cl.nutrivida.backend_nutrivida.model.CitaHistorial;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CitaHistorialRepository extends JpaRepository<CitaHistorial, Long> {
    List<CitaHistorial> findByCita_IdOrderByIdAsc(Long cita);
}
