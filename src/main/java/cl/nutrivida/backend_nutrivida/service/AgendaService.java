package cl.nutrivida.backend_nutrivida.service;

import cl.nutrivida.backend_nutrivida.repository.AgendaBloqueoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class AgendaService {
    private final AgendaBloqueoRepository bloqueos;

    public AgendaService(AgendaBloqueoRepository bloqueos) { this.bloqueos = bloqueos; }

    // Debe adquirirse antes de leer las citas o los horarios que se van a modificar.
    // El bloqueo vive hasta el commit/rollback y funciona entre distintas instancias de Spring.
    @Transactional(propagation = Propagation.MANDATORY)
    public void bloquear() {
        bloqueos.bloquear().orElseThrow(() -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Falta inicializar la agenda con el script SQL del catálogo y las citas"));
    }

    public static LocalDateTime ahora() {
        return LocalDateTime.now(ZoneId.of("America/Santiago"));
    }
}
