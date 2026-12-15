package cl.nutrivida.backend_nutrivida.controller;

import cl.nutrivida.backend_nutrivida.dto.Contratos.CrearUsuario;
import cl.nutrivida.backend_nutrivida.dto.Contratos.CambiarRol;
import cl.nutrivida.backend_nutrivida.dto.Contratos.EditarUsuario;
import cl.nutrivida.backend_nutrivida.dto.Contratos.UsuarioPublico;
import cl.nutrivida.backend_nutrivida.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Usuarios", description = "Operaciones reservadas al rol ADMIN")
@SecurityRequirement(name = "bearerAuth")
@ApiResponse(responseCode = "401", description = "Token ausente, inválido, vencido o cuenta inactiva", content = @Content)
@ApiResponse(responseCode = "403", description = "Se requiere rol ADMIN", content = @Content)
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar usuarios activos e inactivos")
    @ApiResponse(responseCode = "200", description = "Lista de usuarios")
    public List<UsuarioPublico> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar por ID")
    @ApiResponse(responseCode = "200", description = "Usuario encontrado")
    @ApiResponse(responseCode = "400", description = "ID inválido", content = @Content)
    @ApiResponse(responseCode = "404", description = "Usuario inexistente", content = @Content)
    public UsuarioPublico obtenerId(@PathVariable Long id) {
        return service.obtenerId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear una cuenta activa con rol USUARIO")
    @ApiResponse(responseCode = "201", description = "Usuario creado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content)
    @ApiResponse(responseCode = "409", description = "Correo registrado", content = @Content)
    public UsuarioPublico crear(@Valid @RequestBody CrearUsuario datos) {
        return service.crear(datos);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar nombre y apellido por ID")
    @ApiResponse(responseCode = "200", description = "Usuario actualizado")
    @ApiResponse(responseCode = "400", description = "ID o datos inválidos", content = @Content)
    @ApiResponse(responseCode = "404", description = "Usuario inexistente", content = @Content)
    public UsuarioPublico actualizar(@PathVariable Long id, @Valid @RequestBody EditarUsuario datos) {
        return service.actualizar(id, datos);
    }

    @PutMapping("/{id}/rol")
    @Operation(summary = "Asignar rol y vincular profesional (ADMIN)",
            description = "NUTRICIONISTA requiere un profesional existente y exclusivo para la cuenta. "
                    + "Asignar ADMIN o USUARIO libera la vinculación anterior. El administrador conserva su propio rol.")
    @ApiResponse(responseCode = "200", description = "Rol actualizado")
    @ApiResponse(responseCode = "400", description = "Rol o vinculación inválidos", content = @Content)
    @ApiResponse(responseCode = "404", description = "Usuario o profesional inexistente", content = @Content)
    @ApiResponse(responseCode = "409", description = "Profesional ya vinculado o cambio del propio rol ADMIN", content = @Content)
    public UsuarioPublico cambiarRol(@PathVariable @Positive Long id, @Valid @RequestBody CambiarRol datos,
                                    @AuthenticationPrincipal Jwt jwt) {
        return service.cambiarRol(id, Long.valueOf(jwt.getSubject()), datos);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Desactivar por ID", description = "Conserva la fila de Oracle con ACTIVO=N.")
    @ApiResponse(responseCode = "200", description = "Usuario desactivado")
    @ApiResponse(responseCode = "400", description = "ID inválido", content = @Content)
    @ApiResponse(responseCode = "404", description = "Usuario inexistente", content = @Content)
    @ApiResponse(responseCode = "409", description = "El administrador intenta desactivar su propia cuenta", content = @Content)
    public String eliminar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        service.eliminar(id, Long.valueOf(jwt.getSubject()));
        return "Usuario desactivado";
    }
}
