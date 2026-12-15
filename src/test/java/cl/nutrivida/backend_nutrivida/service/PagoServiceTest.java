package cl.nutrivida.backend_nutrivida.service;

import cl.nutrivida.backend_nutrivida.model.Cita;
import cl.nutrivida.backend_nutrivida.model.PagoReserva;
import cl.nutrivida.backend_nutrivida.model.PagoReserva.Estado;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import static org.assertj.core.api.Assertions.assertThat;

class PagoServiceTest {
    private final PagoReserva pago = new PagoReserva(new Cita(), BigDecimal.valueOf(12_000), LocalDateTime.now());

    @Test
    void apruebaSoloRespuestaAutorizadaConMontoOrdenYSesionCoincidentes() {
        assertThat(PagoService.resolver(pago, resultado(12_000, "AUTHORIZED", 0), false)).isEqualTo(Estado.APROBADO);
        assertThat(PagoService.resolver(pago, resultado(11_999, "AUTHORIZED", 0), false)).isEqualTo(Estado.REVISION);
        assertThat(PagoService.resolver(pago, resultado(12_000, "AUTHORIZED", -1), false)).isEqualTo(Estado.REVISION);
        var ajena = new WebpaySandbox.Resultado("otra", pago.getSesion(), 12_000, "AUTHORIZED", 0, "123456");
        assertThat(PagoService.resolver(pago, ajena, false)).isEqualTo(Estado.REVISION);
    }

    @Test
    void distingueConsultaPendienteRechazoYAborto() {
        assertThat(PagoService.resolver(pago, resultado(12_000, "INITIALIZED", 0), false)).isEqualTo(Estado.PENDIENTE);
        assertThat(PagoService.resolver(pago, resultado(12_000, "FAILED", -1), false)).isEqualTo(Estado.RECHAZADO);
        assertThat(PagoService.resolver(pago, resultado(12_000, "INITIALIZED", 0), true)).isEqualTo(Estado.CANCELADO);
    }

    @Test
    void aceptaSoloUnDestinoHttpsDelSandbox() {
        assertThat(WebpaySandbox.urlSandbox("https://webpay3gint.transbank.cl/webpayserver/initTransaction")).isTrue();
        assertThat(WebpaySandbox.urlSandbox("https://webpay3g.transbank.cl/webpayserver/initTransaction")).isFalse();
        assertThat(WebpaySandbox.urlSandbox("https://webpay3gint.transbank.cl.example.test/")).isFalse();
    }

    private WebpaySandbox.Resultado resultado(double monto, String estado, int codigo) {
        return new WebpaySandbox.Resultado(pago.getOrden(), pago.getSesion(), monto, estado, codigo, "123456");
    }
}
