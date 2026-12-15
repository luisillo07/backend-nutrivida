package cl.nutrivida.backend_nutrivida.controller;

import cl.nutrivida.backend_nutrivida.model.MensajeContacto;
import cl.nutrivida.backend_nutrivida.repository.MensajeContactoRepository;
import cl.nutrivida.backend_nutrivida.service.AgendaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/contacto")
public class ContactoController {
    private final MensajeContactoRepository mensajes;

    public ContactoController(MensajeContactoRepository mensajes) { this.mensajes = mensajes; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar consulta general de contacto")
    public Recepcion recibir(@Valid @RequestBody Solicitud datos) {
        var guardado = mensajes.save(new MensajeContacto(datos.nombre(), datos.correo(), datos.telefono(),
                datos.mensaje(), AgendaService.ahora()));
        return new Recepcion(guardado.getId());
    }

    @GetMapping("/mensajes")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Últimas 50 consultas de contacto (ADMIN)")
    public List<MensajeContacto> recientes() { return mensajes.findTop50ByOrderByIdDesc(); }

    public record Solicitud(@NotBlank @Size(max = 120) String nombre,
                            @NotBlank @Email @Size(max = 254) String correo,
                            @NotBlank @Size(max = 20) @Pattern(regexp = "(?:\\+?56)?\\s?9\\s?[0-9]{8}") String telefono,
                            @NotBlank @Size(max = 1500) String mensaje) {}

    public record Recepcion(Long id) {}
}
