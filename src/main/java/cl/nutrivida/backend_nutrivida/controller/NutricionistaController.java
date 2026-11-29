package cl.nutrivida.backend_nutrivida.controller;

import cl.nutrivida.backend_nutrivida.dto.CatalogoContratos.*;
import cl.nutrivida.backend_nutrivida.service.CatalogoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@Validated
@RequestMapping("/api/v1/nutricionistas")
@Tag(name = "Nutricionistas")
@SecurityRequirement(name = "bearerAuth")
public class NutricionistaController {
    private final CatalogoService catalogo;
    public NutricionistaController(CatalogoService catalogo) { this.catalogo = catalogo; }

    @GetMapping
    @Operation(summary = "Listar nutricionistas", description = "Consulta p?blica de activos. incluirInactivos=true requiere Bearer ADMIN.")
    public List<NutricionistaPublico> listar(@RequestParam(defaultValue = "false") boolean incluirInactivos, Authentication auth) {
        return catalogo.nutricionistas(incluirInactivos, auth);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar nutricionista por ID", description = "Los inactivos solo son visibles para ADMIN.")
    public NutricionistaPublico detalle(@PathVariable @Positive Long id, Authentication auth) {
        return catalogo.nutricionista(id, auth);
    }

    @GetMapping("/{id}/disponibilidad")
    @Operation(summary = "Consultar horas ocupadas", description = "Consulta pública. No expone datos personales de las citas. La reserva se valida nuevamente al guardar.")
    public cl.nutrivida.backend_nutrivida.dto.CitaContratos.Disponibilidad disponibilidad(
            @PathVariable @Positive Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) java.time.LocalDate fecha, Authentication auth) {
        return catalogo.disponibilidad(id, fecha, auth);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Crear nutricionista (ADMIN)")
    public NutricionistaPublico crear(@Valid @RequestBody DatosNutricionista datos) {
        return catalogo.guardarNutricionista(null, datos);
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Actualizar nutricionista (ADMIN)")
    public NutricionistaPublico actualizar(@PathVariable @Positive Long id, @Valid @RequestBody DatosNutricionista datos) {
        return catalogo.guardarNutricionista(id, datos);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Desactivar nutricionista (ADMIN)", description = "Eliminaci?n l?gica; conserva los registros hist?ricos.")
    public void desactivar(@PathVariable @Positive Long id) { catalogo.desactivarNutricionista(id); }
}
