package cl.nutrivida.backend_nutrivida.dto;

import cl.nutrivida.backend_nutrivida.model.Cita;
import cl.nutrivida.backend_nutrivida.dto.CatalogoContratos.NutricionistaPublico;
import cl.nutrivida.backend_nutrivida.dto.CatalogoContratos.ServicioPublico;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class CitaContratos {
    private CitaContratos() {}

    @Schema(description = "El propietario se obtiene del JWT. No se admite elegir un ID de paciente ni el estado inicial.")
    public record SolicitudCita(
            @NotBlank @Size(max = 200) String nombre,
            @NotBlank @Size(max = 20) String rut,
            @NotBlank @Email @Size(max = 254) String correo,
            @NotBlank @Size(max = 20) @Pattern(regexp = "(?:\\+?56)?\\s?9\\s?[0-9]{8}") String telefono,
            @NotBlank @Size(max = 20) String nutricionistaCodigo,
            @NotNull @Positive
            @Schema(description = "ID de un servicio existente y activo del catálogo. La reserva ocupa un bloque de 30 minutos, independientemente de la duración informativa del servicio.", example = "1")
            Long idServicio,
            @NotNull LocalDate fecha,
            @NotNull @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]") String hora,
            @NotBlank @Size(max = 2000) String motivo) {
        public SolicitudCita {
            if (correo != null) correo = correo.trim();
            if (telefono != null) telefono = telefono.trim();
        }
    }

    public record Reprogramacion(@NotNull LocalDate fecha,
            @NotNull @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]") String hora) {}

    public record CambioEstado(@NotNull @Pattern(regexp = "Confirmada|Cancelada") String estado) {}

    public record CitaPublica(Long id, Long idPaciente, String nombre, String rut, String correo,
                             String telefono, String nutricionistaCodigo, NutricionistaPublico nutricionista,
                             Long idServicio,
                             @Schema(description = "Servicio asociado, conservado aunque posteriormente sea desactivado") ServicioPublico servicio,
                             LocalDate fecha, String hora, String motivo, LocalDateTime fechaSolicitud, String estado) {
        public static CitaPublica de(Cita c) {
            return new CitaPublica(c.getId(), c.getPaciente().getIdUsuario(), c.getNombre(), c.getRut(),
                    c.getCorreo(), c.getTelefono(), c.getNutricionista().getCodigo(),
                    NutricionistaPublico.de(c.getNutricionista()), c.getServicio().getId(),
                    ServicioPublico.de(c.getServicio()), c.getFecha(), c.getHora(),
                    c.getMotivo(), c.getFechaSolicitud(), c.getEstado());
        }
    }

    @Schema(description = "Solo horas ocupadas, sin datos personales de otros pacientes")
    public record Disponibilidad(LocalDate fecha, List<String> horasOcupadas) {}
}
