package cl.nutrivida.backend_nutrivida.repository;

import cl.nutrivida.backend_nutrivida.model.PagoReserva;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;

public interface PagoReservaRepository extends JpaRepository<PagoReserva, Long> {
    Optional<PagoReserva> findFirstByCita_IdOrderByIdDesc(Long cita);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PagoReserva> findByOrden(String orden);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PagoReserva> findByToken(String token);
}
