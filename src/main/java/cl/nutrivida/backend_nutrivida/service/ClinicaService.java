package cl.nutrivida.backend_nutrivida.service;

import cl.nutrivida.backend_nutrivida.dto.ClinicaContratos.*;
import cl.nutrivida.backend_nutrivida.model.AsignacionClinica;
import cl.nutrivida.backend_nutrivida.model.Medicion;
import cl.nutrivida.backend_nutrivida.model.PlanAlimenticio;
import cl.nutrivida.backend_nutrivida.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.RoundingMode;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ClinicaService {
    private final AsignacionClinicaRepository asignaciones;
    private final MedicionRepository mediciones;
    private final PlanAlimenticioRepository planes;
    private final UsuarioRepository usuarios;
    private final NutricionistaRepository nutricionistas;

    public ClinicaService(AsignacionClinicaRepository asignaciones, MedicionRepository mediciones,
                          PlanAlimenticioRepository planes, UsuarioRepository usuarios,
                          NutricionistaRepository nutricionistas) {
        this.asignaciones = asignaciones;
        this.mediciones = mediciones;
        this.planes = planes;
        this.usuarios = usuarios;
        this.nutricionistas = nutricionistas;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<Asignacion> asignaciones() {
        return asignaciones.findAll().stream().map(Asignacion::de).toList();
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public Asignacion asignar(Long idPaciente, Long idProfesional) {
        var paciente = usuarios.buscarParaActualizar(idPaciente)
                .filter(u -> "USUARIO".equals(u.getRol()) && Character.valueOf('S').equals(u.getActivo()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Paciente activo no encontrado"));
        var profesional = nutricionistas.findById(idProfesional)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profesional no encontrado"));
        if (!usuarios.existsByNutricionista_IdAndRolAndActivo(idProfesional, "NUTRICIONISTA", 'S')) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El profesional necesita una cuenta activa de nutricionista");
        }
        var asignacion = asignaciones.buscarParaActualizar(idPaciente, idProfesional)
                .orElseGet(() -> new AsignacionClinica(paciente, profesional));
        asignacion.activar();
        return Asignacion.de(asignaciones.save(asignacion));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void revocar(Long idPaciente, Long idProfesional) {
        var asignacion = asignaciones.buscarParaActualizar(idPaciente, idProfesional)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Asignación no encontrada"));
        asignacion.revocar();
    }

    @PreAuthorize("hasRole('NUTRICIONISTA')")
    public List<Asignacion> pacientes(Authentication auth) {
        return asignaciones.findByNutricionista_IdAndActivoOrderById(profesional(auth), 'S')
                .stream().map(Asignacion::de).toList();
    }

    @PreAuthorize("hasRole('NUTRICIONISTA')")
    public Seguimiento paciente(Long idPaciente, Authentication auth) {
        return seguimiento(exigirAsignacion(asignaciones.findByPaciente_IdUsuarioAndNutricionista_Id(
                idPaciente, profesional(auth)).orElse(null)));
    }

    @PreAuthorize("hasRole('USUARIO')")
    public List<Seguimiento> propio(Authentication auth) {
        return asignaciones.findByPaciente_IdUsuarioOrderById(Long.valueOf(auth.getName()))
                .stream().map(this::seguimiento).toList();
    }

    @Transactional
    @PreAuthorize("hasRole('NUTRICIONISTA')")
    public Ficha guardarFicha(Long paciente, Ficha datos, Authentication auth) {
        var asignacion = paraActualizar(paciente, auth);
        asignacion.actualizarFicha(datos.antecedentes(), datos.observaciones());
        return datos;
    }

    @Transactional
    @PreAuthorize("hasRole('NUTRICIONISTA')")
    public MedicionPublica registrarMedicion(Long paciente, DatosMedicion datos, Authentication auth) {
        var asignacion = paraActualizar(paciente, auth);
        if (datos.fecha().isAfter(AgendaService.ahora().toLocalDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha de medición no puede estar en el futuro");
        }
        var metros = datos.altura().movePointLeft(2);
        var imc = datos.peso().divide(metros.multiply(metros), 2, RoundingMode.HALF_UP);
        return MedicionPublica.de(mediciones.save(new Medicion(asignacion, datos.fecha(),
                datos.peso(), datos.altura(), datos.cintura(), imc)));
    }

    @Transactional
    @PreAuthorize("hasRole('NUTRICIONISTA')")
    public Plan guardarPlan(Long paciente, Long idPlan, DatosPlan datos, Authentication auth) {
        var asignacion = paraActualizar(paciente, auth);
        if (datos.fechaFin().isBefore(datos.fechaInicio())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha de fin debe ser igual o posterior al inicio");
        }
        var plan = idPlan == null ? new PlanAlimenticio(asignacion)
                : planes.findByIdAndAsignacion_Id(idPlan, asignacion.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan no encontrado"));
        plan.actualizar(datos.objetivo(), datos.indicaciones(), datos.fechaInicio(), datos.fechaFin());
        return Plan.de(planes.save(plan));
    }

    private Seguimiento seguimiento(AsignacionClinica a) {
        return new Seguimiento(Asignacion.de(a), new Ficha(a.getAntecedentes(), a.getObservaciones()),
                mediciones.findByAsignacion_IdOrderByFechaAscIdAsc(a.getId()).stream().map(MedicionPublica::de).toList(),
                planes.findByAsignacion_IdOrderByFechaInicioDescIdDesc(a.getId()).stream().map(Plan::de).toList());
    }

    private AsignacionClinica paraActualizar(Long idPaciente, Authentication auth) {
        return exigirAsignacion(asignaciones.buscarParaActualizar(idPaciente, profesional(auth)).orElse(null));
    }

    private AsignacionClinica exigirAsignacion(AsignacionClinica a) {
        if (a == null || !a.estaActiva() || !"USUARIO".equals(a.getPaciente().getRol())
                || !Character.valueOf('S').equals(a.getPaciente().getActivo())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes una asignación activa para este paciente");
        }
        return a;
    }

    private Long profesional(Authentication auth) {
        return usuarios.findById(Long.valueOf(auth.getName())).map(u -> u.getNutricionista()).map(n -> n.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes un profesional vinculado"));
    }
}
