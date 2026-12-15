package cl.nutrivida.backend_nutrivida.controller;

import cl.nutrivida.backend_nutrivida.dto.CatalogoContratos.*;
import cl.nutrivida.backend_nutrivida.service.CatalogoService;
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
@RequestMapping("/api/v1/categorias")
@Tag(name = "Categorías")
public class CategoriaController {
    private final CatalogoService catalogo;

    public CategoriaController(CatalogoService catalogo) { this.catalogo = catalogo; }

    @GetMapping
    @Operation(summary = "Listar categorías públicas", description = "Solo ADMIN puede incluir inactivas")
    public List<CategoriaPublica> listar(@RequestParam(defaultValue = "false") boolean incluirInactivos, Authentication auth) {
        return catalogo.categorias(incluirInactivos, auth);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar categoría", description = "Solo ADMIN puede consultar una categoría inactiva")
    public CategoriaPublica detalle(@PathVariable @Positive Long id, Authentication auth) { return catalogo.categoria(id, auth); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Crear categoría (ADMIN)")
    public CategoriaPublica crear(@Valid @RequestBody DatosCategoria datos) { return catalogo.guardarCategoria(null, datos); }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Editar categoría (ADMIN)")
    public CategoriaPublica actualizar(@PathVariable @Positive Long id, @Valid @RequestBody DatosCategoria datos) {
        return catalogo.guardarCategoria(id, datos);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Desactivar categoría (ADMIN)", description = "Devuelve 409 mientras tenga servicios activos")
    public void desactivar(@PathVariable @Positive Long id) { catalogo.desactivarCategoria(id); }
}
