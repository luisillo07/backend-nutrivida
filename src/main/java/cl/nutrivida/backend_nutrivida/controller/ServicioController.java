package cl.nutrivida.backend_nutrivida.controller;

import cl.nutrivida.backend_nutrivida.dto.CatalogoContratos.*;
import cl.nutrivida.backend_nutrivida.service.CatalogoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@Validated
@RequestMapping("/api/v1/servicios")
@Tag(name = "Servicios")
@SecurityRequirement(name = "bearerAuth")
public class ServicioController {
    private final CatalogoService catalogo;
    public ServicioController(CatalogoService catalogo) { this.catalogo = catalogo; }

    @GetMapping
    @Operation(summary = "Listar servicios", description = "Consulta p?blica de activos. incluirInactivos=true requiere Bearer ADMIN.")
    public List<ServicioPublico> listar(@RequestParam(defaultValue = "false") boolean incluirInactivos, Authentication auth) {
        return catalogo.servicios(incluirInactivos, auth);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar servicio por ID", description = "Los inactivos solo son visibles para ADMIN.")
    public ServicioPublico detalle(@PathVariable @Positive Long id, Authentication auth) {
        return catalogo.servicio(id, auth);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Crear servicio (ADMIN)")
    public ServicioPublico crear(@Valid @RequestBody DatosServicio datos) {
        return catalogo.guardarServicio(null, datos);
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Actualizar servicio (ADMIN)")
    public ServicioPublico actualizar(@PathVariable @Positive Long id, @Valid @RequestBody DatosServicio datos) {
        return catalogo.guardarServicio(id, datos);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Desactivar servicio (ADMIN)", description = "Eliminaci?n l?gica; conserva los registros hist?ricos.")
    public void desactivar(@PathVariable @Positive Long id) { catalogo.desactivarServicio(id); }
}
