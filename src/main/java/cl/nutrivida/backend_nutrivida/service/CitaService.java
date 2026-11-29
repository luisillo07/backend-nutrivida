package cl.nutrivida.backend_nutrivida.service;

import cl.nutrivida.backend_nutrivida.dto.CitaContratos.*;
import cl.nutrivida.backend_nutrivida.model.Cita;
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
import java.util.Objects;

@Service
@Transactional(readOnly = true)
@PreAuthorize("hasAnyRole('ADMIN', 'USUARIO')")
public class CitaService {
    private final CitaRepository citas;
    private final NutricionistaRepository nutricionistas;
    private final ServicioRepository servicios;
    private final UsuarioRepository usuarios;
    private final AgendaService agenda;

    public CitaService(CitaRepository citas, NutricionistaRepository nutricionistas,
                       ServicioRepository servicios, UsuarioRepository usuarios, AgendaService agenda) {
        this.citas = citas;
        this.nutricionistas = nutricionistas;
        this.servicios = servicios;
        this.usuarios = usuarios;
        this.agenda = agenda;
    }

    public List<CitaPublica> propias(Authentication auth) {
        return citas.findByPacienteIdUsuarioOrderByFechaAscHoraAsc(idUsuario(auth)).stream().map(CitaPublica::de).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<CitaPublica> todas() {
        return citas.findAllByOrderByFechaAscHoraAsc().stream().map(CitaPublica::de).toList();
    }

    public CitaPublica detalle(Long id, Authentication auth) { return CitaPublica.de(buscarPropia(id, auth)); }

    @Transactional
    public CitaPublica crear(SolicitudCita datos, Authentication auth) {
        agenda.bloquear();
        Servicio servicio = servicios.findById(datos.idServicio())
                .filter(s -> Character.valueOf('S').equals(s.getActivo()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un servicio existente y activo"));
        Nutricionista n = nutricionistas.findByCodigo(datos.nutricionistaCodigo())
                .filter(p -> p.getActivo() == 'S')
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un nutricionista disponible"));
        String rut = validarRut(datos.rut());
        validarHorario(n, datos.fecha(), datos.hora(), rut, null);
        Cita c = new Cita();
        c.setPaciente(usuarios.findById(idUsuario(auth)).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario inexistente")));
        c.setNutricionista(n);
        c.setServicio(servicio);
        c.setNombre(datos.nombre().trim());
        c.setRut(rut);
        c.setCorreo(datos.correo().trim().toLowerCase(Locale.ROOT));
        c.setTelefono(datos.telefono().trim());
        c.setFecha(datos.fecha());
        c.setHora(datos.hora());
        c.setMotivo(datos.motivo().trim());
        c.setFechaSolicitud(AgendaService.ahora());
        c.setEstado("Pendiente");
        return CitaPublica.de(citas.saveAndFlush(c));
    }

    @Transactional
    public CitaPublica cambiarEstado(Long id, CambioEstado datos, Authentication auth) {
        if (datos.estado().equals("Confirmada") && !CatalogoService.esAdmin(auth)) prohibido();
        agenda.bloquear();
        Cita c = buscarPropia(id, auth);
        validarModificable(c);
        if (datos.estado().equals("Confirmada")) {
            if (!c.getEstado().equals("Pendiente")) conflicto("La cita ya está confirmada");
            validarHorario(c.getNutricionista(), c.getFecha(), c.getHora(), c.getRut(), c.getId());
        }
        c.setEstado(datos.estado());
        return CitaPublica.de(citas.saveAndFlush(c));
    }

    @Transactional
    @PreAuthorize("hasRole('USUARIO')")
    public CitaPublica reprogramar(Long id, Reprogramacion datos, Authentication auth) {
        agenda.bloquear();
        Cita c = buscarPropia(id, auth);
        validarModificable(c);
        if (c.getNutricionista().getActivo() != 'S') conflicto("El nutricionista ya no está disponible para reprogramar");
        validarHorario(c.getNutricionista(), datos.fecha(), datos.hora(), c.getRut(), c.getId());
        c.setFecha(datos.fecha());
        c.setHora(datos.hora());
        c.setEstado("Pendiente");
        return CitaPublica.de(citas.saveAndFlush(c));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void eliminar(Long id, Authentication auth) {
        agenda.bloquear();
        Cita c = buscarPropia(id, auth);
        if (!c.getEstado().equals("Cancelada")) conflicto("Solo se pueden eliminar citas canceladas");
        citas.delete(c);
        citas.flush();
    }

    private void validarModificable(Cita c) {
        if (!List.of("Pendiente", "Confirmada").contains(c.getEstado())) conflicto("La cita ya está cancelada");
        if (!c.getFecha().atTime(LocalTime.parse(c.getHora())).isAfter(AgendaService.ahora())) {
            conflicto("Solo se pueden modificar citas futuras");
        }
    }

    private void validarHorario(Nutricionista n, LocalDate fecha, String hora, String rut, Long excluida) {
        if (!fecha.atTime(LocalTime.parse(hora)).isAfter(AgendaService.ahora())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cita debe tener una fecha y hora futuras");
        }
        if (!CatalogoService.horarioValido(n, fecha, hora)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Selecciona un día de atención y un bloque de 30 minutos dentro del horario del nutricionista");
        }
        int inicio = LocalTime.parse(hora).toSecondOfDay() / 60;
        for (Cita otra : citas.findByFechaAndEstadoNot(fecha, "Cancelada")) {
            if (Objects.equals(otra.getId(), excluida)) continue;
            int comienzo = LocalTime.parse(otra.getHora()).toSecondOfDay() / 60;
            if (inicio < comienzo + 30 && inicio + 30 > comienzo) {
                if (otra.getNutricionista().getId().equals(n.getId())) conflicto("El nutricionista ya tiene una cita en ese horario");
                if (otra.getRut().equals(rut)) {
                    conflicto("El paciente ya tiene una cita en ese horario");
                }
            }
        }
    }

    private Cita buscarPropia(Long id, Authentication auth) {
        Cita c = citas.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada"));
        if (!CatalogoService.esAdmin(auth) && !c.getPaciente().getIdUsuario().equals(idUsuario(auth))) prohibido();
        return c;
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
