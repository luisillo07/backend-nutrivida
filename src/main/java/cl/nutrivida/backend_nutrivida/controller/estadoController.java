package cl.nutrivida.backend_nutrivida.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class estadoController {
    
    @GetMapping("/estado")
    @io.swagger.v3.oas.annotations.Operation(summary = "Consultar el estado del backend")
    public ResponseEntity<String> getEstado() {
        return ResponseEntity.ok("El backend está funcionando correctamente.");
    }

}
