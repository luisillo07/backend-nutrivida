package cl.nutrivida.backend_nutrivida.service;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.time.ZoneId;
import static org.assertj.core.api.Assertions.assertThat;

class RecordatorioServiceTest {
    @Test
    void incluyeHastaVeinticuatroHorasYExcluyeCitasYaIniciadas() {
        var fecha = LocalDate.of(2030, 1, 7);
        var ahora = fecha.atTime(11, 0).atZone(ZoneId.of("America/Santiago"));
        var limite = ahora.plusHours(24);

        assertThat(RecordatorioService.enVentana(fecha, "11:00", ahora, limite)).isFalse();
        assertThat(RecordatorioService.enVentana(fecha, "11:30", ahora, limite)).isTrue();
        assertThat(RecordatorioService.enVentana(fecha.plusDays(1), "11:00", ahora, limite)).isTrue();
        assertThat(RecordatorioService.enVentana(fecha.plusDays(1), "11:30", ahora, limite)).isFalse();
    }
}
