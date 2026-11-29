package cl.nutrivida.backend_nutrivida.repository;

import cl.nutrivida.backend_nutrivida.model.AgendaBloqueo;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

public interface AgendaBloqueoRepository extends JpaRepository<AgendaBloqueo, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AgendaBloqueo a where a.id = 1")
    Optional<AgendaBloqueo> bloquear();
}
