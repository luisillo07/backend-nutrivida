package cl.nutrivida.backend_nutrivida.dto;

import cl.nutrivida.backend_nutrivida.model.AsignacionClinica;
import cl.nutrivida.backend_nutrivida.model.Medicion;
import cl.nutrivida.backend_nutrivida.model.PlanAlimenticio;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ClinicaContratos {
    private ClinicaContratos() {}

    public record Asignacion(Long idPaciente, String paciente, Long idNutricionista, String nutricionista, boolean activa) {
        public static Asignacion de(AsignacionClinica a) {
            var p = a.getPaciente();
            var n = a.getNutricionista();
            return new Asignacion(p.getIdUsuario(), p.getNombre() + " " + p.getApellido(),
                    n.getId(), n.getNombre(), a.estaActiva());
        }
    }

    public record Ficha(@Size(max = 2000) String antecedentes, @Size(max = 2000) String observaciones) {}

    public record DatosMedicion(@NotNull LocalDate fecha,
            @NotNull @DecimalMin("0.10") @Digits(integer = 3, fraction = 2) BigDecimal peso,
            @NotNull @DecimalMin("10") @DecimalMax("300") @Digits(integer = 3, fraction = 2) BigDecimal altura,
            @NotNull @DecimalMin("0.10") @Digits(integer = 3, fraction = 2) BigDecimal cintura) {}

    public record MedicionPublica(Long id, LocalDate fecha, BigDecimal peso, BigDecimal altura,
                                  BigDecimal cintura, BigDecimal imc) {
        public static MedicionPublica de(Medicion m) {
            return new MedicionPublica(m.getId(), m.getFecha(), m.getPeso(), m.getAltura(), m.getCintura(), m.getImc());
        }
    }

    public record DatosPlan(@NotBlank @Size(max = 500) String objetivo,
                            @NotBlank @Size(max = 2000) String indicaciones,
                            @NotNull LocalDate fechaInicio, @NotNull LocalDate fechaFin) {}

    public record Plan(Long id, String objetivo, String indicaciones, LocalDate fechaInicio, LocalDate fechaFin) {
        public static Plan de(PlanAlimenticio p) {
            return new Plan(p.getId(), p.getObjetivo(), p.getIndicaciones(), p.getFechaInicio(), p.getFechaFin());
        }
    }

    public record Seguimiento(Asignacion asignacion, Ficha ficha, List<MedicionPublica> mediciones, List<Plan> planes) {}
}
