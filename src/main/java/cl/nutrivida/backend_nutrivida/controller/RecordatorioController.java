package cl.nutrivida.backend_nutrivida.controller;

import cl.nutrivida.backend_nutrivida.service.RecordatorioService;
import cl.nutrivida.backend_nutrivida.service.RecordatorioService.Recordatorio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/recordatorios")
@PreAuthorize("hasRole('USUARIO')")
@SecurityRequirement(name = "bearerAuth")
public class RecordatorioController {
    private final RecordatorioService recordatorios;

    public RecordatorioController(RecordatorioService recordatorios) { this.recordatorios = recordatorios; }

    @GetMapping
    @Operation(summary = "Mis recordatorios de citas confirmadas próximas")
    public List<Recordatorio> propios(Authentication auth) {
        return recordatorios.consultar(Long.valueOf(auth.getName()));
    }
}
