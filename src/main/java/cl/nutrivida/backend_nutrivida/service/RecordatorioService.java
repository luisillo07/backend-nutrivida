package cl.nutrivida.backend_nutrivida.service;

import cl.nutrivida.backend_nutrivida.model.Cita;
import cl.nutrivida.backend_nutrivida.model.RecordatorioCita;
import cl.nutrivida.backend_nutrivida.repository.CitaRepository;
import cl.nutrivida.backend_nutrivida.repository.RecordatorioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

@Service
public class RecordatorioService {
    private static final ZoneId ZONA_CLINICA = ZoneId.of("America/Santiago");
    private final CitaRepository citas;
    private final RecordatorioRepository recordatorios;

    public RecordatorioService(CitaRepository citas, RecordatorioRepository recordatorios) {
        this.citas = citas;
        this.recordatorios = recordatorios;
    }

    @Scheduled(fixedDelay = 60_000)
    public void generar() {
        ZonedDateTime ahora = ZonedDateTime.now(ZONA_CLINICA);
        ZonedDateTime limite = ahora.plusHours(24);
        for (Cita cita : citas.confirmadasSinRecordatorio(ahora.toLocalDate(), limite.toLocalDate())) {
            if (enVentana(cita.getFecha(), cita.getHora(), ahora, limite)) guardar(cita, ahora);
        }
    }

    private void guardar(Cita cita, ZonedDateTime ahora) {
        try {
            recordatorios.saveAndFlush(new RecordatorioCita(cita, ahora.toLocalDateTime()));
        } catch (DataIntegrityViolationException fallo) {
            if (!recordatorios.existsByCita_IdAndFechaCitaAndHoraCita(cita.getId(), cita.getFecha(), cita.getHora())) throw fallo;
        }
    }

    @Transactional(readOnly = true)
    public List<Recordatorio> consultar(Long paciente) {
        ZonedDateTime ahora = ZonedDateTime.now(ZONA_CLINICA);
        ZonedDateTime limite = ahora.plusHours(24);
        return recordatorios.vigentes(paciente, ahora.toLocalDate()).stream()
                .filter(r -> enVentana(r.getFechaCita(), r.getHoraCita(), ahora, limite))
                .map(r -> new Recordatorio(r.getId(), r.getCita().getId(), r.getCita().getServicioComprobante(),
                        r.getCita().getProfesionalComprobante(), r.getFechaCita(), r.getHoraCita(), r.getGeneradoEn()))
                .toList();
    }

    static boolean enVentana(LocalDate fecha, String hora, ZonedDateTime ahora, ZonedDateTime limite) {
        ZonedDateTime inicio = fecha.atTime(LocalTime.parse(hora)).atZone(ZONA_CLINICA);
        return inicio.isAfter(ahora) && !inicio.isAfter(limite);
    }

    public record Recordatorio(Long id, Long idCita, String servicio, String profesional, LocalDate fecha,
                              String hora, LocalDateTime generadoEn) {}
}
