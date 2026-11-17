package cl.nutrivida.backend_nutrivida.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class estadoController {
    
    @GetMapping("/estado")
    public ResponseEntity<String> getEstado() {
        return ResponseEntity.ok("El backend está funcionando correctamente.");
    }

}
