package cl.nutrivida.backend_nutrivida.dto;

import cl.nutrivida.backend_nutrivida.model.Usuario;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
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

    public record EditarUsuario(@NotBlank String nombre, @NotBlank String apellido) {}

    public record Perfil(Long id, String nombre, String apellido, String correo, String rol) {
        public static Perfil de(Usuario usuario) {
            return new Perfil(usuario.getIdUsuario(), usuario.getNombre(),
                    usuario.getApellido(), usuario.getCorreo(), usuario.getRol());
        }
    }

    public record Sesion(String token, String tipo, Perfil usuario) {}

    public record UsuarioPublico(Long idUsuario, String nombre, String apellido, String correo,
                                 String rol, Character activo, LocalDateTime fechaCreacion) {
        public static UsuarioPublico de(Usuario usuario) {
            return new UsuarioPublico(usuario.getIdUsuario(), usuario.getNombre(),
                    usuario.getApellido(), usuario.getCorreo(), usuario.getRol(),
                    usuario.getActivo(), usuario.getFechaCreacion());
        }
    }
}
