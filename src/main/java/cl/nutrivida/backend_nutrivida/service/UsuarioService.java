package cl.nutrivida.backend_nutrivida.service;

import cl.nutrivida.backend_nutrivida.dto.Contratos.CrearUsuario;
import cl.nutrivida.backend_nutrivida.dto.Contratos.EditarUsuario;
import cl.nutrivida.backend_nutrivida.dto.Contratos.Perfil;
import cl.nutrivida.backend_nutrivida.dto.Contratos.UsuarioPublico;
import cl.nutrivida.backend_nutrivida.model.Usuario;
import cl.nutrivida.backend_nutrivida.repository.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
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
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository repo, PasswordEncoder passwordEncoder) {
        this.repo = repo;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UsuarioPublico> listar() {
        return repo.findAll().stream().map(UsuarioPublico::de).toList();
    }

    public UsuarioPublico obtenerId(Long id) {
        return UsuarioPublico.de(buscar(id));
    }

    public Perfil perfil(Long id) {
        return Perfil.de(buscar(id));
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
        usuario.setNombre(datos.nombre().trim());
        usuario.setApellido(datos.apellido().trim());
        return UsuarioPublico.de(usuario);
    }

    @Transactional
    public void eliminar(Long id, Long administrador) {
        if (id.equals(administrador)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No puedes desactivar tu propia cuenta");
        }
        Usuario usuario = buscar(id);
        usuario.setActivo('N');
    }

    private Usuario buscar(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    private ResponseStatusException correoDuplicado() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado");
    }
}
