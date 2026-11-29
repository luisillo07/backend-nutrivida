package cl.nutrivida.backend_nutrivida.controller;

import cl.nutrivida.backend_nutrivida.dto.CitaContratos.*;
import cl.nutrivida.backend_nutrivida.service.CitaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@Validated
@RequestMapping("/api/v1/citas")
@Tag(name = "Citas")
@SecurityRequirement(name = "bearerAuth")
public class CitaController {
    private final CitaService citas;
    public CitaController(CitaService citas) { this.citas = citas; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Solicitar cita", description = "ADMIN o USUARIO. Requiere idServicio de un servicio existente y activo y nutricionista disponible. Propietario desde JWT; estado inicial Pendiente. Bloques de 30 minutos, sin duración variable por servicio. Servicio inválido o inactivo: 400. Conflictos de horario: 409.")
    public CitaPublica crear(@Valid @RequestBody SolicitudCita datos, Authentication auth) { return citas.crear(datos, auth); }

    @GetMapping
    @Operation(summary = "Listar las citas propias")
    public List<CitaPublica> propias(Authentication auth) { return citas.propias(auth); }

    @GetMapping("/administracion")
    @Operation(summary = "Listar todas las citas (ADMIN)")
    public List<CitaPublica> todas() { return citas.todas(); }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una cita", description = "Propietario o ADMIN. Otra cuenta recibe 403; cita inexistente, 404.")
    public CitaPublica detalle(@PathVariable @Positive Long id, Authentication auth) { return citas.detalle(id, auth); }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Confirmar o cancelar cita", description = "ADMIN confirma Pendiente → Confirmada. Propietario o ADMIN cancela Pendiente/Confirmada → Cancelada. Solo citas futuras.")
    public CitaPublica estado(@PathVariable @Positive Long id, @Valid @RequestBody CambioEstado datos, Authentication auth) {
        return citas.cambiarEstado(id, datos, auth);
    }

    @PutMapping("/{id}/reprogramacion")
    @Operation(summary = "Reprogramar una cita propia (USUARIO)", description = "Solo futuras Pendiente o Confirmada. Valida disponibilidad y vuelve a Pendiente.")
    public CitaPublica reprogramar(@PathVariable @Positive Long id, @Valid @RequestBody Reprogramacion datos, Authentication auth) {
        return citas.reprogramar(id, datos, auth);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar una cita Cancelada (ADMIN)")
    public void eliminar(@PathVariable @Positive Long id, Authentication auth) { citas.eliminar(id, auth); }
}
