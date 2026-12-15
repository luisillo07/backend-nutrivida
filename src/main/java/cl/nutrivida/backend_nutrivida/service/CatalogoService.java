package cl.nutrivida.backend_nutrivida.service;

import cl.nutrivida.backend_nutrivida.dto.CatalogoContratos.*;
import cl.nutrivida.backend_nutrivida.dto.CitaContratos.Disponibilidad;
import cl.nutrivida.backend_nutrivida.model.Categoria;
import cl.nutrivida.backend_nutrivida.model.Nutricionista;
import cl.nutrivida.backend_nutrivida.model.Servicio;
import cl.nutrivida.backend_nutrivida.repository.CitaRepository;
import cl.nutrivida.backend_nutrivida.repository.CategoriaRepository;
import cl.nutrivida.backend_nutrivida.repository.NutricionistaRepository;
import cl.nutrivida.backend_nutrivida.repository.ServicioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalTime;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class CatalogoService {
    private final ServicioRepository servicios;
    private final NutricionistaRepository nutricionistas;
    private final CitaRepository citas;
    private final AgendaService agenda;
    private final CategoriaRepository categorias;

    public CatalogoService(ServicioRepository servicios, NutricionistaRepository nutricionistas,
                           CitaRepository citas, AgendaService agenda, CategoriaRepository categorias) {
        this.servicios = servicios;
        this.nutricionistas = nutricionistas;
        this.citas = citas;
        this.agenda = agenda;
        this.categorias = categorias;
    }

    public static boolean esAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private void validarInactivos(boolean incluir, Authentication auth) {
        if (incluir && !esAdmin(auth)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Solo ADMIN puede consultar elementos inactivos");
    }

    public List<ServicioPublico> servicios(boolean incluirInactivos, Authentication auth) {
        validarInactivos(incluirInactivos, auth);
        int cupos = cuposProximos();
        return (incluirInactivos ? servicios.findAllByOrderByIdAsc() : servicios.findByActivoOrderByIdAsc('S'))
                .stream().map(s -> ServicioPublico.de(s, cupos)).toList();
    }

    public ServicioPublico servicio(Long id, Authentication auth) {
        Servicio s = buscarServicio(id);
        if (s.getActivo() != 'S' && !esAdmin(auth)) throw noEncontrado();
        return ServicioPublico.de(s, cuposProximos());
    }

    public List<CategoriaPublica> categorias(boolean incluirInactivas, Authentication auth) {
        validarInactivos(incluirInactivas, auth);
        return (incluirInactivas ? categorias.findAllByOrderByNombreAsc() : categorias.findByActivoOrderByNombreAsc('S'))
                .stream().map(CategoriaPublica::de).toList();
    }

    public CategoriaPublica categoria(Long id, Authentication auth) {
        Categoria categoria = buscarCategoria(id);
        if (categoria.getActivo() != 'S' && !esAdmin(auth)) throw noEncontrado();
        return CategoriaPublica.de(categoria);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public CategoriaPublica guardarCategoria(Long id, DatosCategoria datos) {
        agenda.bloquear();
        String nombre = datos.nombre().trim();
        if (categorias.existsByNombreIgnoreCaseAndIdNot(nombre, id == null ? 0L : id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una categoría con ese nombre");
        }
        Categoria categoria = id == null ? new Categoria() : buscarCategoria(id);
        if (id != null && "N".equals(datos.activo())) verificarBajaCategoria(id);
        categoria.setNombre(nombre);
        categoria.setActivo(datos.activo().charAt(0));
        return CategoriaPublica.de(categorias.saveAndFlush(categoria));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void desactivarCategoria(Long id) {
        agenda.bloquear();
        Categoria categoria = buscarCategoria(id);
        verificarBajaCategoria(id);
        categoria.setActivo('N');
    }

    private void verificarBajaCategoria(Long id) {
        if (servicios.existsByCategoria_IdAndActivo(id, 'S')) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Reasigna los servicios activos antes de desactivar la categoría");
        }
    }

    public List<NutricionistaPublico> nutricionistas(boolean incluirInactivos, Authentication auth) {
        validarInactivos(incluirInactivos, auth);
        return (incluirInactivos ? nutricionistas.findAllByOrderByIdAsc() : nutricionistas.findByActivoOrderByIdAsc('S'))
                .stream().map(NutricionistaPublico::de).toList();
    }

    public NutricionistaPublico nutricionista(Long id, Authentication auth) {
        Nutricionista n = buscarNutricionista(id);
        if (n.getActivo() != 'S' && !esAdmin(auth)) throw noEncontrado();
        return NutricionistaPublico.de(n);
    }

    public Disponibilidad disponibilidad(Long id, LocalDate fecha, Authentication auth) {
        var profesional = buscarNutricionista(id);
        if (profesional.getActivo() != 'S' && !esAdmin(auth)) throw noEncontrado();
        List<String> ocupadas = citas.horasOcupadas(id, fecha);
        List<String> bloqueadas = ocupadas;
        if (auth instanceof JwtAuthenticationToken) {
            Long cuenta = Long.valueOf(auth.getName());
            bloqueadas = citas.findByFechaAndEstadoNot(fecha, "Cancelada").stream()
                    .filter(c -> id.equals(c.getNutricionista().getId()) || cuenta.equals(c.getPaciente().getIdUsuario()))
                    .map(c -> c.getHora()).toList();
        }
        return new Disponibilidad(fecha, ocupadas, AgendaService.franjasLibres(profesional, fecha, bloqueadas, AgendaService.ahora()));
    }

    private int cuposProximos() {
        var ahora = AgendaService.ahora();
        LocalDate inicio = ahora.toLocalDate();
        var ocupadas = citas.ocupacionEntre(inicio, inicio.plusDays(6)).stream().collect(Collectors.groupingBy(
                o -> new Jornada(o.getIdProfesional(), o.getFecha()), Collectors.mapping(CitaRepository.Ocupacion::getHora, Collectors.toList())));
        int total = 0;
        for (var profesional : nutricionistas.findByActivoOrderByIdAsc('S')) {
            for (int dia = 0; dia < 7; dia++) {
                LocalDate fecha = inicio.plusDays(dia);
                total += AgendaService.franjasLibres(profesional, fecha,
                        ocupadas.getOrDefault(new Jornada(profesional.getId(), fecha), List.of()), ahora).size();
            }
        }
        return total;
    }

    private record Jornada(Long profesional, LocalDate fecha) {}

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ServicioPublico guardarServicio(Long id, DatosServicio datos) {
        agenda.bloquear();
        String codigo = datos.codigo().toUpperCase(Locale.ROOT);
        if (servicios.existsByCodigoAndIdNot(codigo, id == null ? 0L : id)) throw codigoDuplicado();
        Servicio s = id == null ? new Servicio() : buscarServicio(id);
        Categoria categoria = datos.idCategoria() == null ? s.getCategoria() : buscarCategoria(datos.idCategoria());
        if (categoria == null && datos.tipo() != null && !datos.tipo().isBlank()) {
            categoria = categorias.findByNombreIgnoreCase(datos.tipo().trim()).orElse(null);
        }
        if (categoria == null || ("S".equals(datos.activo()) && categoria.getActivo() != 'S')) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona una categoría válida para el servicio");
        }
        boolean actualizaOferta = datos.idCategoria() != null || datos.destacado() != null
                || datos.umbralCritico() != null || datos.precioOferta() != null;
        var oferta = actualizaOferta ? datos.precioOferta() : s.getPrecioOferta();
        if (oferta != null && oferta.compareTo(datos.precio()) >= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El precio de oferta debe ser menor que el precio normal");
        }
        s.setCodigo(codigo);
        s.setCategoria(categoria);
        s.setTipo(categoria.getNombre());
        s.setNombre(datos.nombre().trim());
        s.setDuracion(datos.duracion().trim());
        s.setModalidad(datos.modalidad().trim());
        s.setProfesional(datos.profesional().trim());
        s.setPrecio(datos.precio());
        s.setDescripcion(datos.descripcion().trim());
        s.setActivo(datos.activo().charAt(0));
        s.setPrecioOferta(oferta);
        if (datos.destacado() != null) s.setDestacado(datos.destacado() ? 'S' : 'N');
        if (datos.umbralCritico() != null) s.setUmbralCritico(datos.umbralCritico());
        return ServicioPublico.de(servicios.saveAndFlush(s), cuposProximos());
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void desactivarServicio(Long id) {
        agenda.bloquear();
        buscarServicio(id).setActivo('N');
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public NutricionistaPublico guardarNutricionista(Long id, DatosNutricionista datos) {
        agenda.bloquear();
        String codigo = datos.codigo().toUpperCase(Locale.ROOT);
        if (nutricionistas.existsByCodigoAndIdNot(codigo, id == null ? 0L : id)) throw codigoDuplicado();
        LocalTime inicio = LocalTime.parse(datos.horaInicio());
        LocalTime fin = LocalTime.parse(datos.horaFin());
        if (!fin.isAfter(inicio) || java.time.Duration.between(inicio, fin).toMinutes() < 30) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El horario debe permitir al menos una cita de 30 minutos");
        }
        Nutricionista n = id == null ? new Nutricionista() : buscarNutricionista(id);
        if (id != null) {
            var ahora = AgendaService.ahora();
            boolean incompatible = citas.findByNutricionistaIdAndEstadoNotAndFechaGreaterThanEqual(id, "Cancelada", ahora.toLocalDate())
                    .stream().filter(c -> c.getFecha().atTime(LocalTime.parse(c.getHora())).isAfter(ahora))
                    .anyMatch(c -> !horarioValido(datos.diasSemana(), datos.horaInicio(), datos.horaFin(),
                            c.getFecha().getDayOfWeek().getValue() % 7, c.getHora()));
            if (incompatible) throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El nuevo horario es incompatible con citas futuras existentes");
        }
        n.setCodigo(codigo);
        n.setNombre(datos.nombre().trim());
        n.setEspecialidad(datos.especialidad().trim());
        n.setDiasAtencion(datos.diasAtencion().trim());
        n.setDiasSemana(datos.diasSemana().stream().distinct().sorted().map(String::valueOf).collect(Collectors.joining(",")));
        n.setHoraInicio(datos.horaInicio());
        n.setHoraFin(datos.horaFin());
        n.setDescripcion(datos.descripcion().trim());
        n.setImagen(datos.imagen().trim());
        n.setActivo(datos.activo().charAt(0));
        return NutricionistaPublico.de(nutricionistas.saveAndFlush(n));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void desactivarNutricionista(Long id) {
        agenda.bloquear();
        buscarNutricionista(id).setActivo('N');
    }

    public static boolean horarioValido(Nutricionista n, java.time.LocalDate fecha, String hora) {
        List<Integer> dias = Arrays.stream(n.getDiasSemana().split(",")).map(Integer::valueOf).toList();
        return horarioValido(dias, n.getHoraInicio(), n.getHoraFin(), fecha.getDayOfWeek().getValue() % 7, hora);
    }

    private static boolean horarioValido(List<Integer> dias, String apertura, String cierre, int dia, String hora) {
        long inicio = LocalTime.parse(hora).toSecondOfDay() / 60;
        long abre = LocalTime.parse(apertura).toSecondOfDay() / 60;
        long cierra = LocalTime.parse(cierre).toSecondOfDay() / 60;
        return dias.contains(dia) && inicio >= abre && inicio + 30 <= cierra && (inicio - abre) % 30 == 0;
    }

    private Servicio buscarServicio(Long id) {
        return servicios.findById(id).orElseThrow(CatalogoService::noEncontrado);
    }

    private Categoria buscarCategoria(Long id) {
        return categorias.findById(id).orElseThrow(CatalogoService::noEncontrado);
    }

    private Nutricionista buscarNutricionista(Long id) {
        return nutricionistas.findById(id).orElseThrow(CatalogoService::noEncontrado);
    }

    private static ResponseStatusException noEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Elemento de catálogo no encontrado");
    }

    private static ResponseStatusException codigoDuplicado() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "El código ya está registrado");
    }
}
