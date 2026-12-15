package cl.nutrivida.backend_nutrivida.controller;

import cl.nutrivida.backend_nutrivida.dto.Contratos.CrearUsuario;
import cl.nutrivida.backend_nutrivida.dto.Contratos.Credenciales;
import cl.nutrivida.backend_nutrivida.dto.Contratos.EditarUsuario;
import cl.nutrivida.backend_nutrivida.dto.Contratos.Perfil;
import cl.nutrivida.backend_nutrivida.dto.Contratos.Sesion;
import cl.nutrivida.backend_nutrivida.dto.Contratos.UsuarioPublico;
import cl.nutrivida.backend_nutrivida.service.AuthService;
import cl.nutrivida.backend_nutrivida.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final UsuarioService usuarioService;

    public AuthController(AuthService authService, UsuarioService usuarioService) {
        this.authService = authService;
        this.usuarioService = usuarioService;
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registro público de una cuenta USUARIO")
    @ApiResponse(responseCode = "201", description = "Cuenta creada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content)
    @ApiResponse(responseCode = "409", description = "Correo registrado", content = @Content)
    public UsuarioPublico registro(@Valid @RequestBody CrearUsuario datos) {
        return usuarioService.crear(datos);
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión", description = "Operación pública. Emite un token Bearer de 30 minutos.")
    @ApiResponse(responseCode = "200", description = "Sesión iniciada",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = Sesion.class)))
    @ApiResponse(responseCode = "400", description = "Campos obligatorios ausentes o formato inválido", content = @Content)
    @ApiResponse(responseCode = "401", description = "Credenciales incorrectas o cuenta inactiva", content = @Content)
    public ResponseEntity<?> login(@Valid @RequestBody Credenciales datos) {
        return authService.login(datos);
    }

    @GetMapping("/sesion")
    @Operation(summary = "Consultar la sesión actual (ADMIN, NUTRICIONISTA o USUARIO)")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "Perfil actual")
    @ApiResponse(responseCode = "401", description = "Token inválido, ausente, vencido o cuenta inactiva", content = @Content)
    public Perfil sesion(@AuthenticationPrincipal Jwt jwt) {
        return usuarioService.perfil(Long.valueOf(jwt.getSubject()));
    }

    @GetMapping("/perfil")
    @Operation(summary = "Consultar el perfil propio (ADMIN, NUTRICIONISTA o USUARIO)")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "Perfil de la cuenta autenticada")
    @ApiResponse(responseCode = "401", description = "Sesión inválida, vencida o cuenta inactiva", content = @Content)
    public Perfil perfil(@AuthenticationPrincipal Jwt jwt) {
        return usuarioService.perfil(Long.valueOf(jwt.getSubject()));
    }

    @PutMapping("/perfil")
    @Operation(summary = "Actualizar el perfil propio (ADMIN, NUTRICIONISTA o USUARIO)",
            description = "Actualiza nombre y apellido. La cuenta se identifica mediante el JWT.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "Perfil actualizado")
    @ApiResponse(responseCode = "400", description = "Nombre o apellido inválido", content = @Content)
    @ApiResponse(responseCode = "401", description = "Sesión inválida, vencida o cuenta inactiva", content = @Content)
    public Perfil actualizarPerfil(@Valid @RequestBody EditarUsuario datos, @AuthenticationPrincipal Jwt jwt) {
        return usuarioService.actualizarPerfil(Long.valueOf(jwt.getSubject()), datos);
    }
}
