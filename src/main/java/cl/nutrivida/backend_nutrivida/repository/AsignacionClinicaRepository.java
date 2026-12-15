package cl.nutrivida.backend_nutrivida.repository;

import cl.nutrivida.backend_nutrivida.model.AsignacionClinica;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface AsignacionClinicaRepository extends JpaRepository<AsignacionClinica, Long> {
    List<AsignacionClinica> findByPaciente_IdUsuarioOrderById(Long idPaciente);
    List<AsignacionClinica> findByNutricionista_IdAndActivoOrderById(Long idProfesional, Character activo);
    Optional<AsignacionClinica> findByPaciente_IdUsuarioAndNutricionista_Id(Long paciente, Long profesional);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AsignacionClinica a where a.paciente.idUsuario = :paciente and a.nutricionista.id = :profesional")
    Optional<AsignacionClinica> buscarParaActualizar(@Param("paciente") Long paciente, @Param("profesional") Long profesional);
}
