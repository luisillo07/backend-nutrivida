package cl.nutrivida.backend_nutrivida.service;

import cl.nutrivida.backend_nutrivida.dto.Contratos.CambiarRol;
import cl.nutrivida.backend_nutrivida.dto.Contratos.CrearUsuario;
import cl.nutrivida.backend_nutrivida.dto.Contratos.EditarUsuario;
import cl.nutrivida.backend_nutrivida.dto.Contratos.Perfil;
import cl.nutrivida.backend_nutrivida.dto.Contratos.UsuarioPublico;
import cl.nutrivida.backend_nutrivida.model.Nutricionista;
import cl.nutrivida.backend_nutrivida.model.Usuario;
import cl.nutrivida.backend_nutrivida.repository.NutricionistaRepository;
import cl.nutrivida.backend_nutrivida.repository.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Service
public class UsuarioService {

    private final UsuarioRepository repo;
    private final NutricionistaRepository nutricionistas;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository repo, NutricionistaRepository nutricionistas, PasswordEncoder passwordEncoder) {
        this.repo = repo;
        this.nutricionistas = nutricionistas;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UsuarioPublico> listar() {
        return repo.findAll().stream().map(UsuarioPublico::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioPublico obtenerId(Long id) {
        return UsuarioPublico.de(buscar(id));
    }

    @Transactional(readOnly = true)
    public Perfil perfil(Long id) {
        return Perfil.de(exigirActiva(repo.findById(id).orElse(null)));
    }

    @Transactional
    public Perfil actualizarPerfil(Long id, EditarUsuario datos) {
        Usuario usuario = exigirActiva(repo.buscarParaActualizar(id).orElse(null));
        actualizarNombre(usuario, datos);
        return Perfil.de(usuario);
    }

    public UsuarioPublico crear(CrearUsuario datos) {
        if (datos.contrasena().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña admite hasta 72 bytes UTF-8");
        }

        String correo = datos.correo().toLowerCase(Locale.ROOT);
        if (repo.existsByCorreo(correo)) {
            throw correoDuplicado();
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(datos.nombre().trim());
        usuario.setApellido(datos.apellido().trim());
        usuario.setCorreo(correo);
        usuario.setContrasenaHash(passwordEncoder.encode(datos.contrasena()));
        usuario.setRol("USUARIO");
        usuario.setActivo('S');
        try {
            return UsuarioPublico.de(repo.saveAndFlush(usuario));
        } catch (DataIntegrityViolationException ex) {
            if (repo.existsByCorreo(correo)) throw correoDuplicado();
            throw ex;
        }
    }

    @Transactional
    public UsuarioPublico actualizar(Long id, EditarUsuario datos) {
        Usuario usuario = buscar(id);
        actualizarNombre(usuario, datos);
        return UsuarioPublico.de(usuario);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioPublico cambiarRol(Long id, Long administrador, CambiarRol datos) {
        if (id.equals(administrador) && !"ADMIN".equals(datos.rol())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No puedes cambiar el rol de tu propia cuenta de administrador");
        }
        boolean esNutricionista = "NUTRICIONISTA".equals(datos.rol());
        if (esNutricionista != (datos.idNutricionista() != null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, esNutricionista
                    ? "Selecciona el profesional que se vinculará a la cuenta"
                    : "Solo las cuentas de nutricionista pueden vincularse a un profesional");
        }
        Usuario usuario = repo.buscarParaActualizar(id).orElseThrow(UsuarioService::usuarioNoEncontrado);
        Nutricionista profesional = null;
        if (esNutricionista) {
            profesional = nutricionistas.findById(datos.idNutricionista()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "El profesional seleccionado no existe"));
            if (repo.existsByNutricionista_IdAndIdUsuarioNot(profesional.getId(), id)) {
                throw profesionalYaVinculado();
            }
        }
        usuario.setRol(datos.rol());
        usuario.setNutricionista(profesional);
        try {
            return UsuarioPublico.de(repo.saveAndFlush(usuario));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El rol o la vinculación entran en conflicto con una restricción de datos", ex);
        }
    }

    @Transactional
    public void eliminar(Long id, Long administrador) {
        if (id.equals(administrador)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No puedes desactivar tu propia cuenta");
        }
        Usuario usuario = buscar(id);
        usuario.setActivo('N');
    }

    private static void actualizarNombre(Usuario usuario, EditarUsuario datos) {
        usuario.setNombre(datos.nombre().trim());
        usuario.setApellido(datos.apellido().trim());
    }

    private static Usuario exigirActiva(Usuario usuario) {
        if (usuario == null || !Character.valueOf('S').equals(usuario.getActivo())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cuenta inactiva o inexistente");
        }
        return usuario;
    }

    private Usuario buscar(Long id) {
        return repo.findById(id).orElseThrow(UsuarioService::usuarioNoEncontrado);
    }

    private static ResponseStatusException usuarioNoEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado");
    }

    private static ResponseStatusException profesionalYaVinculado() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "El profesional ya está vinculado a otra cuenta");
    }

    private ResponseStatusException correoDuplicado() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado");
    }
}
