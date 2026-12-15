package cl.nutrivida.backend_nutrivida.controller;

import cl.nutrivida.backend_nutrivida.dto.CitaContratos.*;
import cl.nutrivida.backend_nutrivida.service.CitaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.time.LocalDate;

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
    @ApiResponse(responseCode = "409", description = "Conflicto de horario de paciente o nutricionista")
    public CitaPublica crear(@Valid @RequestBody SolicitudCita datos, Authentication auth) { return citas.crear(datos, auth); }

    @GetMapping
    @Operation(summary = "Listar las citas propias")
    public List<CitaPublica> propias(Authentication auth) { return citas.propias(auth); }

    @GetMapping("/administracion")
    @Operation(summary = "Listar todas las citas (ADMIN)")
    public List<CitaPublica> todas() { return citas.todas(); }

    @GetMapping("/agenda")
    @Operation(summary = "Agenda del nutricionista autenticado")
    public List<CitaPublica> agenda(Authentication auth) { return citas.agendaProfesional(auth); }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una cita", description = "Paciente propietario, nutricionista de la cita o ADMIN. El motivo se omite en administración.")
    public CitaPublica detalle(@PathVariable @Positive Long id, Authentication auth) { return citas.detalle(id, auth); }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Registrar estado de la cita", description = "El nutricionista de la cita confirma y registra atención o inasistencia. El propietario o ADMIN cancela citas futuras.")
    @ApiResponse(responseCode = "409", description = "Conflicto de horario, fecha o transición")
    public CitaPublica estado(@PathVariable @Positive Long id, @Valid @RequestBody CambioEstado datos, Authentication auth) {
        return citas.cambiarEstado(id, datos, auth);
    }

    @PutMapping("/{id}/reprogramacion")
    @Operation(summary = "Reprogramar una cita propia (USUARIO)", description = "Solo futuras Pendiente o Confirmada. Valida disponibilidad y vuelve a Pendiente.")
    @ApiResponse(responseCode = "409", description = "Conflicto de horario o transición")
    public CitaPublica reprogramar(@PathVariable @Positive Long id, @Valid @RequestBody Reprogramacion datos, Authentication auth) {
        return citas.reprogramar(id, datos, auth);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Archivar una cita cancelada (ADMIN)", description = "Conserva historial y comprobante")
    public void eliminar(@PathVariable @Positive Long id, Authentication auth) { citas.eliminar(id, auth); }

    @GetMapping("/{id}/disponibilidad")
    @Operation(summary = "Horarios disponibles para reprogramar (USUARIO propietario)", description = "Excluye la reserva que se reprograma")
    public Disponibilidad disponibilidad(@PathVariable @Positive Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha, Authentication auth) {
        return citas.disponibilidadReprogramacion(id, fecha, auth);
    }

    @GetMapping("/{id}/comprobante")
    @Operation(summary = "Recuperar comprobante de reserva", description = "Paciente propietario, nutricionista de la cita o ADMIN")
    public Comprobante comprobante(@PathVariable @Positive Long id, Authentication auth) {
        return citas.comprobante(id, auth);
    }

    @GetMapping("/{id}/historial")
    @Operation(summary = "Historial persistente de cambios", description = "Paciente propietario, nutricionista de la cita o ADMIN")
    public List<Evento> historial(@PathVariable @Positive Long id, Authentication auth) {
        return citas.historial(id, auth);
    }
}
