package cl.nutrivida.backend_nutrivida.repository;

import cl.nutrivida.backend_nutrivida.model.RecordatorioCita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface RecordatorioRepository extends JpaRepository<RecordatorioCita, Long> {
    boolean existsByCita_IdAndFechaCitaAndHoraCita(Long idCita, LocalDate fecha, String hora);

    @Query("select r from RecordatorioCita r join fetch r.cita c where c.paciente.idUsuario = :paciente "
            + "and c.estado = 'Confirmada' and r.fechaCita = c.fecha and r.horaCita = c.hora and c.fecha >= :hoy "
            + "order by r.fechaCita, r.horaCita")
    List<RecordatorioCita> vigentes(@Param("paciente") Long paciente, @Param("hoy") LocalDate hoy);
}
