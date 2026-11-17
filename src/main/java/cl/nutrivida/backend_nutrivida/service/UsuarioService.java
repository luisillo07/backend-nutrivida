package cl.nutrivida.backend_nutrivida.service;

import cl.nutrivida.backend_nutrivida.model.Usuario;
import cl.nutrivida.backend_nutrivida.repository.UsuarioRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class UsuarioService {

    @Autowired
    private UsuarioRepository repo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // LISTAR USUARIOS
    public ResponseEntity<?> listar() {
        List<Usuario> lista = repo.findAll();
        return ResponseEntity.ok(lista);
    }

    // OBTENER POR ID
    public ResponseEntity<?> obtenerId(Long id) {
        Optional<Usuario> usuario = repo.findById(id);

        if (usuario.isPresent()) {
            return ResponseEntity.ok(usuario.get());
        }

        return ResponseEntity.status(404)
                .body("Usuario no encontrado");
    }

    // REGISTRAR USUARIO
    public ResponseEntity<?> crear(Map<String, String> datos) {

        String nombre = datos.get("nombre");
        String apellido = datos.get("apellido");
        String correo = datos.get("correo");
        String contrasena = datos.get("contrasena");

        if (nombre == null || nombre.trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("El nombre es obligatorio");
        }

        if (apellido == null || apellido.trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("El apellido es obligatorio");
        }

        if (correo == null || correo.trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("El correo es obligatorio");
        }

        if (contrasena == null || contrasena.length() < 8) {
            return ResponseEntity.badRequest()
                    .body("La contraseña debe tener al menos 8 caracteres");
        }

        correo = correo.trim().toLowerCase(java.util.Locale.ROOT);

        if (repo.existsByCorreo(correo)) {
            return ResponseEntity.status(409)
                    .body("El correo ya está registrado");
        }

        Usuario usuario = new Usuario();

        usuario.setNombre(nombre.trim());
        usuario.setApellido(apellido.trim());
        usuario.setCorreo(correo);

        usuario.setContrasenaHash(
                passwordEncoder.encode(contrasena)
        );

        usuario.setRol("USUARIO");
        usuario.setActivo('S');

        Usuario nuevo = repo.save(usuario);

        return ResponseEntity.status(201).body(nuevo);
    }

    // ACTUALIZAR USUARIO
    public ResponseEntity<?> actualizar(Long id, Usuario datos) {

        Optional<Usuario> resultado = repo.findById(id);

        if (resultado.isEmpty()) {
            return ResponseEntity.status(404)
                    .body("Usuario no encontrado");
        }

        if (datos.getNombre() == null ||
                datos.getNombre().trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("El nombre es obligatorio");
        }

        if (datos.getApellido() == null ||
                datos.getApellido().trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("El apellido es obligatorio");
        }

        Usuario usuario = resultado.get();

        usuario.setNombre(datos.getNombre().trim());
        usuario.setApellido(datos.getApellido().trim());

        Usuario actualizado = repo.save(usuario);

        return ResponseEntity.ok(actualizado);
    }

    // ELIMINAR USUARIO
    public ResponseEntity<?> eliminar(Long id) {

        Optional<Usuario> resultado = repo.findById(id);

        if (resultado.isEmpty()) {
            return ResponseEntity.status(404)
                    .body("Usuario no encontrado");
        }

        Usuario usuario = resultado.get();
        usuario.setActivo('N');

        repo.save(usuario);

        return ResponseEntity.ok("Usuario desactivado");
    }
}
