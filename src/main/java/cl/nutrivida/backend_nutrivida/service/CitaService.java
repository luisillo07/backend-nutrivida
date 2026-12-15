package cl.nutrivida.backend_nutrivida.service;

import cl.nutrivida.backend_nutrivida.dto.CitaContratos.*;
import cl.nutrivida.backend_nutrivida.model.Cita;
import cl.nutrivida.backend_nutrivida.model.CitaHistorial;
import cl.nutrivida.backend_nutrivida.model.Nutricionista;
import cl.nutrivida.backend_nutrivida.model.Servicio;
import cl.nutrivida.backend_nutrivida.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
@PreAuthorize("hasAnyRole('ADMIN', 'USUARIO', 'NUTRICIONISTA')")
public class CitaService {
    private final CitaRepository citas;
    private final NutricionistaRepository nutricionistas;
    private final ServicioRepository servicios;
    private final UsuarioRepository usuarios;
    private final AgendaService agenda;
    private final CitaHistorialRepository historial;

    public CitaService(CitaRepository citas, NutricionistaRepository nutricionistas,
                       ServicioRepository servicios, UsuarioRepository usuarios, AgendaService agenda,
                       CitaHistorialRepository historial) {
        this.citas = citas;
        this.nutricionistas = nutricionistas;
        this.servicios = servicios;
        this.usuarios = usuarios;
        this.agenda = agenda;
        this.historial = historial;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'USUARIO')")
    public List<CitaPublica> propias(Authentication auth) {
        return citas.findByPacienteIdUsuarioOrderByFechaAscHoraAsc(idUsuario(auth)).stream()
                .map(c -> CitaPublica.de(c, true)).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<CitaPublica> todas() {
        return citas.findByArchivadaOrderByFechaAscHoraAsc('N').stream().map(c -> CitaPublica.de(c, false)).toList();
    }

    @PreAuthorize("hasRole('NUTRICIONISTA')")
    public List<CitaPublica> agendaProfesional(Authentication auth) {
        return citas.findByNutricionista_IdAndArchivadaOrderByFechaAscHoraAsc(profesional(auth), 'N')
                .stream().map(c -> CitaPublica.de(c, true)).toList();
    }

    public CitaPublica detalle(Long id, Authentication auth) {
        return CitaPublica.de(buscarAutorizada(id, auth), !CatalogoService.esAdmin(auth));
    }

    public Comprobante comprobante(Long id, Authentication auth) {
        return Comprobante.de(buscarAutorizada(id, auth));
    }

    public List<Evento> historial(Long id, Authentication auth) {
        buscarAutorizada(id, auth);
        return historial.findByCita_IdOrderByIdAsc(id).stream().map(Evento::de).toList();
    }

    @PreAuthorize("hasRole('USUARIO')")
    public Disponibilidad disponibilidadReprogramacion(Long id, LocalDate fecha, Authentication auth) {
        Cita c = buscarAutorizada(id, auth);
        validarModificable(c);
        var ocupadas = conflictos(c.getNutricionista(), fecha, c.getRut(), idUsuario(auth), id).stream()
                .map(Cita::getHora).toList();
        return new Disponibilidad(fecha, ocupadas,
                AgendaService.franjasLibres(c.getNutricionista(), fecha, ocupadas, AgendaService.ahora()));
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'USUARIO')")
    public CitaPublica crear(SolicitudCita datos, Authentication auth) {
        agenda.bloquear();
        Servicio servicio = servicios.findById(datos.idServicio())
                .filter(s -> Character.valueOf('S').equals(s.getActivo()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un servicio existente y activo"));
        Nutricionista n = nutricionistas.findByCodigo(datos.nutricionistaCodigo())
                .filter(p -> p.getActivo() == 'S')
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un nutricionista disponible"));
        String rut = validarRut(datos.rut());
        var paciente = usuarios.findById(idUsuario(auth)).filter(u -> Character.valueOf('S').equals(u.getActivo()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario inexistente o inactivo"));
        validarHorario(n, datos.fecha(), datos.hora(), rut, paciente.getIdUsuario(), null);
        Cita c = new Cita();
        c.setPaciente(paciente);
        c.setNutricionista(n);
        c.setServicio(servicio);
        String nombre = paciente.getNombre() + " " + paciente.getApellido();
        int longitud = Math.min(nombre.codePointCount(0, nombre.length()), 200);
        c.setNombre(nombre.substring(0, nombre.offsetByCodePoints(0, longitud)));
        c.setRut(rut);
        if (paciente.getCorreo().length() > 254) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El correo de la cuenta excede el largo admitido en reservas");
        }
        c.setCorreo(paciente.getCorreo());
        c.setTelefono(datos.telefono().trim());
        c.setFecha(datos.fecha());
        c.setHora(datos.hora());
        c.setMotivo(datos.motivo().trim());
        c.setFechaSolicitud(AgendaService.ahora());
        c.setEstado("Pendiente");
        c.prepararComprobante();
        Cita guardada = citas.saveAndFlush(c);
        registrar(guardada, "RESERVADA", auth);
        return CitaPublica.de(guardada, !CatalogoService.esAdmin(auth));
    }

    @Transactional
    public CitaPublica cambiarEstado(Long id, CambioEstado datos, Authentication auth) {
        boolean cancela = datos.estado().equals("Cancelada");
        boolean puedeCambiar = cancela ? !esProfesional(auth) : esProfesional(auth);
        if (!puedeCambiar) prohibido();
        agenda.bloquear();
        Cita c = buscarAutorizada(id, auth);
        if (datos.estado().equals("Confirmada")) {
            validarModificable(c);
            if (!c.getEstado().equals("Pendiente")) conflicto("Solo se pueden confirmar citas pendientes");
            if (c.getNutricionista().getActivo() != 'S' || c.getServicio().getActivo() != 'S') {
                conflicto("El servicio o profesional ya no está disponible");
            }
            validarHorario(c.getNutricionista(), c.getFecha(), c.getHora(), c.getRut(), c.getPaciente().getIdUsuario(), c.getId());
        } else if (cancela) {
            validarModificable(c);
        } else if (!c.getEstado().equals("Confirmada") || inicioCita(c).isAfter(AgendaService.ahora())) {
            conflicto("Solo se puede registrar atención o inasistencia en citas confirmadas cuyo horario ya comenzó");
        }
        c.setEstado(datos.estado());
        registrar(c, "ESTADO", auth);
        return CitaPublica.de(c, !CatalogoService.esAdmin(auth));
    }

    @Transactional
    @PreAuthorize("hasRole('USUARIO')")
    public CitaPublica reprogramar(Long id, Reprogramacion datos, Authentication auth) {
        agenda.bloquear();
        Cita c = buscarAutorizada(id, auth);
        validarModificable(c);
        if (c.getNutricionista().getActivo() != 'S' || c.getServicio().getActivo() != 'S') {
            conflicto("El servicio o profesional ya no está disponible para reprogramar");
        }
        validarHorario(c.getNutricionista(), datos.fecha(), datos.hora(), c.getRut(), idUsuario(auth), c.getId());
        c.setFecha(datos.fecha());
        c.setHora(datos.hora());
        c.setEstado("Pendiente");
        registrar(c, "REPROGRAMADA", auth);
        return CitaPublica.de(c, true);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void eliminar(Long id, Authentication auth) {
        agenda.bloquear();
        Cita c = buscarAutorizada(id, auth);
        if (!c.getEstado().equals("Cancelada")) conflicto("Solo se pueden archivar citas canceladas");
        if (!c.estaArchivada()) {
            c.archivar();
            registrar(c, "ARCHIVADA", auth);
        }
    }

    private void validarModificable(Cita c) {
        if (!List.of("Pendiente", "Confirmada").contains(c.getEstado())) conflicto("El estado de la cita no permite esta operación");
        if (!inicioCita(c).isAfter(AgendaService.ahora())) {
            conflicto("Solo se pueden modificar citas futuras");
        }
    }

    private java.time.LocalDateTime inicioCita(Cita c) { return c.getFecha().atTime(LocalTime.parse(c.getHora())); }

    private void validarHorario(Nutricionista n, LocalDate fecha, String hora, String rut, Long paciente, Long excluida) {
        if (!fecha.atTime(LocalTime.parse(hora)).isAfter(AgendaService.ahora())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cita debe tener una fecha y hora futuras");
        }
        if (!CatalogoService.horarioValido(n, fecha, hora)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Selecciona un día de atención y un bloque de 30 minutos dentro del horario del nutricionista");
        }
        for (Cita otra : conflictos(n, fecha, rut, paciente, excluida)) {
            if (AgendaService.cruzan(hora, otra.getHora())) {
                if (otra.getNutricionista().getId().equals(n.getId())) conflicto("El nutricionista ya tiene una cita en ese horario");
                conflicto("El paciente ya tiene una cita en ese horario");
            }
        }
    }

    private List<Cita> conflictos(Nutricionista n, LocalDate fecha, String rut, Long paciente, Long excluida) {
        return citas.findByFechaAndEstadoNot(fecha, "Cancelada").stream()
                .filter(c -> !c.getId().equals(excluida) && (c.getNutricionista().getId().equals(n.getId())
                        || c.getPaciente().getIdUsuario().equals(paciente) || c.getRut().equals(rut))).toList();
    }

    private Cita buscarAutorizada(Long id, Authentication auth) {
        Cita c = citas.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada"));
        if (CatalogoService.esAdmin(auth)) return c;
        if (esProfesional(auth)) {
            if (!c.getNutricionista().getId().equals(profesional(auth))) prohibido();
        } else if (!c.getPaciente().getIdUsuario().equals(idUsuario(auth))) prohibido();
        return c;
    }

    private void registrar(Cita c, String accion, Authentication auth) {
        historial.save(new CitaHistorial(c, accion, AgendaService.ahora(), idUsuario(auth)));
    }

    private boolean esProfesional(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_NUTRICIONISTA"));
    }

    private Long profesional(Authentication auth) {
        return usuarios.findById(idUsuario(auth)).map(u -> u.getNutricionista()).map(Nutricionista::getId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes un profesional vinculado"));
    }

    private Long idUsuario(Authentication auth) { return Long.valueOf(auth.getName()); }

    private void prohibido() { throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para gestionar esta cita"); }
    private void conflicto(String mensaje) { throw new ResponseStatusException(HttpStatus.CONFLICT, mensaje); }

    private String validarRut(String valor) {
        String rut = valor.replaceAll("[.\\s-]", "").toUpperCase(Locale.ROOT);
        if (!rut.matches("[1-9][0-9]{0,7}[0-9K]")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa un RUT válido");
        }
        String cuerpo = rut.substring(0, rut.length() - 1);
        int suma = 0, factor = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += (cuerpo.charAt(i) - '0') * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }
        int resultado = 11 - suma % 11;
        String digito = resultado == 11 ? "0" : resultado == 10 ? "K" : String.valueOf(resultado);
        if (!rut.endsWith(digito)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El dígito verificador del RUT es incorrecto");
        return rut;
    }
}
