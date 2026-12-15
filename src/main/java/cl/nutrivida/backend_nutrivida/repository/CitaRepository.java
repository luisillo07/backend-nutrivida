package cl.nutrivida.backend_nutrivida.repository;

import cl.nutrivida.backend_nutrivida.model.Cita;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CitaRepository extends JpaRepository<Cita, Long> {
    Optional<Cita> findByIdAndPaciente_IdUsuario(Long id, Long paciente);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cita c where c.id = :id and c.paciente.idUsuario = :paciente")
    Optional<Cita> bloquearPropiaParaPago(@Param("id") Long id, @Param("paciente") Long paciente);

    interface TotalEstado {
        String getEstado();
        long getCantidad();
    }

    interface TotalProfesional {
        Long getId();
        String getNombre();
        long getCantidad();
    }

    @Query("select c.estado as estado, count(c) as cantidad from Cita c "
            + "where c.fecha between :desde and :hasta group by c.estado")
    List<TotalEstado> contarPorEstado(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    @Query("select c.nutricionista.id as id, c.nutricionista.nombre as nombre, count(c) as cantidad from Cita c "
            + "where c.fecha between :desde and :hasta group by c.nutricionista.id, c.nutricionista.nombre "
            + "order by count(c) desc, c.nutricionista.nombre asc")
    List<TotalProfesional> contarPorProfesional(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    @Query("select c from Cita c where c.estado = 'Confirmada' and c.fecha between :desde and :hasta "
            + "and not exists (select r.id from RecordatorioCita r "
            + "where r.cita = c and r.fechaCita = c.fecha and r.horaCita = c.hora)")
    List<Cita> confirmadasSinRecordatorio(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    interface Ocupacion {
        Long getIdProfesional();
        LocalDate getFecha();
        String getHora();
    }

    @Query("select c.nutricionista.id as idProfesional, c.fecha as fecha, c.hora as hora from Cita c "
            + "where c.fecha between :inicio and :fin and c.estado <> 'Cancelada'")
    List<Ocupacion> ocupacionEntre(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

    @EntityGraph(attributePaths = {"paciente", "nutricionista", "servicio"})
    List<Cita> findByNutricionista_IdAndArchivadaOrderByFechaAscHoraAsc(Long id, Character archivada);
    @EntityGraph(attributePaths = {"paciente", "nutricionista", "servicio"})
    List<Cita> findByPacienteIdUsuarioOrderByFechaAscHoraAsc(Long id);

    @EntityGraph(attributePaths = {"paciente", "nutricionista", "servicio"})
    List<Cita> findByArchivadaOrderByFechaAscHoraAsc(Character archivada);

    @Override
    @EntityGraph(attributePaths = {"paciente", "nutricionista", "servicio"})
    Optional<Cita> findById(Long id);

    @EntityGraph(attributePaths = {"paciente", "nutricionista"})
    List<Cita> findByFechaAndEstadoNot(LocalDate fecha, String estado);

    @EntityGraph(attributePaths = {"paciente", "nutricionista"})
    List<Cita> findByNutricionistaIdAndEstadoNotAndFechaGreaterThanEqual(Long id, String estado, LocalDate fecha);

    @Query("select c.hora from Cita c where c.nutricionista.id = :id and c.fecha = :fecha and c.estado <> 'Cancelada'")
    List<String> horasOcupadas(Long id, LocalDate fecha);
}
