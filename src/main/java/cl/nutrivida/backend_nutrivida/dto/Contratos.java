package cl.nutrivida.backend_nutrivida.dto;

import cl.nutrivida.backend_nutrivida.model.Usuario;
import cl.nutrivida.backend_nutrivida.model.Nutricionista;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class Contratos {
    private Contratos() {}

    public record Credenciales(
            @NotBlank @Email String correo,
            @NotBlank @Schema(format = "password") String contrasena) {
        public Credenciales {
            if (correo != null) correo = correo.trim();
        }
    }

    public record CrearUsuario(
            @NotBlank String nombre,
            @NotBlank String apellido,
            @NotBlank @Email String correo,
            @NotBlank @Size(min = 8)
            @Schema(format = "password", description = "Entre 8 caracteres y 72 bytes UTF-8")
            String contrasena) {
        public CrearUsuario {
            if (correo != null) correo = correo.trim();
        }
    }

    public record EditarUsuario(@NotBlank @Size(max = 255) String nombre,
                                 @NotBlank @Size(max = 255) String apellido) {}

    public record CambiarRol(
            @NotBlank @Pattern(regexp = Usuario.ROLES_ADMITIDOS)
            @Schema(allowableValues = {"ADMIN", "NUTRICIONISTA", "USUARIO"}) String rol,
            @Positive @Schema(description = "Obligatorio para NUTRICIONISTA. Para los demás roles debe omitirse o ser null.")
            Long idNutricionista) {}

    public record ProfesionalVinculado(Long id, String nombre) {
        static ProfesionalVinculado de(Nutricionista profesional) {
            return profesional == null ? null : new ProfesionalVinculado(profesional.getId(), profesional.getNombre());
        }
    }

    public record Perfil(Long id, String nombre, String apellido, String correo, String rol,
                         ProfesionalVinculado nutricionista) {
        public static Perfil de(Usuario usuario) {
            return new Perfil(usuario.getIdUsuario(), usuario.getNombre(),
                    usuario.getApellido(), usuario.getCorreo(), usuario.getRol(),
                    ProfesionalVinculado.de(usuario.getNutricionista()));
        }
    }

    public record Sesion(String token, String tipo, Perfil usuario) {}

    public record UsuarioPublico(Long idUsuario, String nombre, String apellido, String correo,
                                 String rol, Character activo, LocalDateTime fechaCreacion,
                                 ProfesionalVinculado nutricionista) {
        public static UsuarioPublico de(Usuario usuario) {
            return new UsuarioPublico(usuario.getIdUsuario(), usuario.getNombre(),
                    usuario.getApellido(), usuario.getCorreo(), usuario.getRol(),
                    usuario.getActivo(), usuario.getFechaCreacion(),
                    ProfesionalVinculado.de(usuario.getNutricionista()));
        }
    }
}
