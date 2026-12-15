package cl.nutrivida.backend_nutrivida.controller;

import cl.nutrivida.backend_nutrivida.repository.CitaRepository;
import cl.nutrivida.backend_nutrivida.service.AgendaService;
import cl.nutrivida.backend_nutrivida.service.CatalogoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reportes")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class ReporteController {
    private final CitaRepository citas;
    private final CatalogoService catalogo;

    public ReporteController(CitaRepository citas, CatalogoService catalogo) {
        this.citas = citas;
        this.catalogo = catalogo;
    }

    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "Resumen administrativo", description = "Fechas de cita inclusivas, incluidas las archivadas. Disponibilidad crítica actual.")
    public Reporte resumen(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                           Authentication auth) {
        LocalDate hoy = AgendaService.ahora().toLocalDate();
        LocalDate inicio = desde == null ? hoy.withDayOfMonth(1) : desde;
        LocalDate fin = hasta == null ? hoy.withDayOfMonth(hoy.lengthOfMonth()) : hasta;
        if (inicio.isAfter(fin)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El inicio debe ser igual o anterior al fin.");

        Map<String, Long> estados = new LinkedHashMap<>();
        for (String estado : List.of("Pendiente", "Confirmada", "Atendida", "Cancelada", "Inasistencia")) {
            estados.put(estado, 0L);
        }
        citas.contarPorEstado(inicio, fin).forEach(fila -> estados.put(fila.getEstado(), fila.getCantidad()));
        long total = estados.values().stream().mapToLong(Long::longValue).sum();
        long inasistencias = estados.get("Inasistencia");
        long conResultado = estados.get("Atendida") + inasistencias;
        Double tasa = conResultado == 0 ? null : 100.0 * inasistencias / conResultado;
        var profesionales = citas.contarPorProfesional(inicio, fin).stream()
                .map(p -> new Profesional(p.getId(), p.getNombre(), p.getCantidad())).toList();
        var criticos = catalogo.servicios(false, auth).stream()
                .filter(s -> Boolean.TRUE.equals(s.disponibilidadCritica()))
                .map(s -> new ServicioCritico(s.id(), s.nombre(), s.cuposProximos(), s.umbralCritico())).toList();
        return new Reporte(inicio, fin, total, estados, tasa, profesionales, criticos);
    }

    public record Reporte(LocalDate desde, LocalDate hasta, long total, Map<String, Long> estados, Double tasaInasistencia,
                          List<Profesional> profesionales, List<ServicioCritico> serviciosCriticos) {}

    public record Profesional(Long id, String nombre, long cantidad) {}
    public record ServicioCritico(Long id, String nombre, int cupos, int umbral) {}
}
