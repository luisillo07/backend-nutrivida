package cl.nutrivida.backend_nutrivida.controller;

import cl.nutrivida.backend_nutrivida.dto.ClinicaContratos.*;
import cl.nutrivida.backend_nutrivida.service.ClinicaService;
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
@RequestMapping("/api/v1/clinica")
@Tag(name = "Clínica")
@SecurityRequirement(name = "bearerAuth")
public class ClinicaController {
    private final ClinicaService clinica;

    public ClinicaController(ClinicaService clinica) { this.clinica = clinica; }

    @GetMapping("/asignaciones")
    @Operation(summary = "Consultar asignaciones (ADMIN)", description = "Devuelve solo datos de la asignación")
    public List<Asignacion> asignaciones() { return clinica.asignaciones(); }

    @PutMapping("/asignaciones/{paciente}/{profesional}")
    @Operation(summary = "Asignar paciente a nutricionista (ADMIN)")
    public Asignacion asignar(@PathVariable @Positive Long paciente, @PathVariable @Positive Long profesional) {
        return clinica.asignar(paciente, profesional);
    }

    @DeleteMapping("/asignaciones/{paciente}/{profesional}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Revocar acceso clínico del profesional (ADMIN)", description = "Conserva los registros del paciente")
    public void revocar(@PathVariable @Positive Long paciente, @PathVariable @Positive Long profesional) {
        clinica.revocar(paciente, profesional);
    }

    @GetMapping("/pacientes")
    @Operation(summary = "Mis pacientes asignados (NUTRICIONISTA)")
    public List<Asignacion> pacientes(Authentication auth) { return clinica.pacientes(auth); }

    @GetMapping("/pacientes/{paciente}")
    @Operation(summary = "Seguimiento del paciente asignado (NUTRICIONISTA)")
    public Seguimiento paciente(@PathVariable @Positive Long paciente, Authentication auth) {
        return clinica.paciente(paciente, auth);
    }

    @PutMapping("/pacientes/{paciente}/ficha")
    @Operation(summary = "Actualizar ficha del paciente asignado (NUTRICIONISTA)")
    public Ficha ficha(@PathVariable @Positive Long paciente, @Valid @RequestBody Ficha datos, Authentication auth) {
        return clinica.guardarFicha(paciente, datos, auth);
    }

    @PostMapping("/pacientes/{paciente}/mediciones")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar medición de paciente asignado (NUTRICIONISTA)", description = "Peso en kg, altura y cintura en cm. Calcula el IMC.")
    public MedicionPublica medicion(@PathVariable @Positive Long paciente, @Valid @RequestBody DatosMedicion datos, Authentication auth) {
        return clinica.registrarMedicion(paciente, datos, auth);
    }

    @PostMapping("/pacientes/{paciente}/planes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear plan de un paciente asignado (NUTRICIONISTA)")
    public Plan plan(@PathVariable @Positive Long paciente, @Valid @RequestBody DatosPlan datos, Authentication auth) {
        return clinica.guardarPlan(paciente, null, datos, auth);
    }

    @PutMapping("/pacientes/{paciente}/planes/{plan}")
    @Operation(summary = "Actualizar un plan de la asignación propia (NUTRICIONISTA)")
    public Plan actualizarPlan(@PathVariable @Positive Long paciente, @PathVariable @Positive Long plan,
                               @Valid @RequestBody DatosPlan datos, Authentication auth) {
        return clinica.guardarPlan(paciente, plan, datos, auth);
    }

    @GetMapping("/seguimiento")
    @Operation(summary = "Mi seguimiento nutricional (USUARIO)")
    public List<Seguimiento> propio(Authentication auth) { return clinica.propio(auth); }
}
