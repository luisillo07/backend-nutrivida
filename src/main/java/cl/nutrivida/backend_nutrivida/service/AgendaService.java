package cl.nutrivida.backend_nutrivida.service;

import cl.nutrivida.backend_nutrivida.repository.AgendaBloqueoRepository;
import cl.nutrivida.backend_nutrivida.model.Nutricionista;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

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

    public static boolean cruzan(String primera, String segunda) {
        long diferencia = java.time.Duration.between(LocalTime.parse(primera), LocalTime.parse(segunda)).toMinutes();
        return Math.abs(diferencia) < 30;
    }

    public static List<String> franjasLibres(Nutricionista n, LocalDate fecha, List<String> ocupadas, LocalDateTime ahora) {
        if (n.getActivo() != 'S' || !CatalogoService.horarioValido(n, fecha, n.getHoraInicio())) return List.of();
        int fin = LocalTime.parse(n.getHoraFin()).toSecondOfDay() / 60;
        int apertura = LocalTime.parse(n.getHoraInicio()).toSecondOfDay() / 60;
        List<String> libres = new ArrayList<>();
        for (int minuto = apertura; minuto + 30 <= fin; minuto += 30) {
            var inicio = LocalTime.ofSecondOfDay(minuto * 60L);
            String hora = inicio.toString();
            if (fecha.atTime(inicio).isAfter(ahora) && ocupadas.stream().noneMatch(o -> cruzan(hora, o))) {
                libres.add(hora);
            }
        }
        return libres;
    }
}
