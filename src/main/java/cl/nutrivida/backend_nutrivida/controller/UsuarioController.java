package cl.nutrivida.backend_nutrivida.controller;

import cl.nutrivida.backend_nutrivida.model.Usuario;
import cl.nutrivida.backend_nutrivida.service.UsuarioService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    @Autowired
    private UsuarioService service;

    // LISTAR USUARIOS
    @GetMapping
    public ResponseEntity<?> listar() {
        return service.listar();
    }

    // OBTENER USUARIO POR ID
    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerId(@PathVariable Long id) {
        return service.obtenerId(id);
    }

    // CREAR USUARIO
    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Map<String, String> datos) {
        return service.crear(datos);
    }

    // ACTUALIZAR USUARIO
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(
            @PathVariable Long id,
            @RequestBody Usuario usuario) {
        return service.actualizar(id, usuario);
    }

    // ELIMINAR USUARIO
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {
        return service.eliminar(id);
    }
}

