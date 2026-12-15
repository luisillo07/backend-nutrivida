package cl.nutrivida.backend_nutrivida.service;

import cl.transbank.common.IntegrationType;
import cl.transbank.webpay.common.WebpayOptions;
import cl.transbank.webpay.exception.TransactionCommitException;
import cl.transbank.webpay.exception.TransactionCreateException;
import cl.transbank.webpay.exception.TransactionStatusException;
import cl.transbank.webpay.webpayplus.WebpayPlus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;

@Component
public class WebpaySandbox {
    private static final String COMERCIO_INTEGRACION = "597055555532";
    private final WebpayPlus.Transaction transacciones;
    private final String retorno;

    public WebpaySandbox(@Value("${NUTRIVIDA_WEBPAY_API_KEY:}") String clave,
                         @Value("${NUTRIVIDA_WEBPAY_RETURN_URL:http://localhost:8081/api/v1/pagos/webpay/retorno}") String retorno) {
        this.retorno = retorno;
        transacciones = clave.isBlank() ? null : new WebpayPlus.Transaction(
                new WebpayOptions(COMERCIO_INTEGRACION, clave.trim(), IntegrationType.TEST, 8_000));
    }

    public boolean habilitado() { return transacciones != null; }

    public Checkout crear(String orden, String sesion, BigDecimal monto) {
        var transaccion = exigirIntegracion();
        try {
            var respuesta = transaccion.create(orden, sesion, monto.doubleValue(), retorno);
            if (!urlSandbox(respuesta.getUrl()) || respuesta.getToken() == null
                    || !respuesta.getToken().matches("[A-Za-z0-9_-]{1,64}")) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Webpay devolvió una sesión inválida.");
            }
            return new Checkout(respuesta.getUrl(), respuesta.getToken());
        } catch (IOException | TransactionCreateException fallo) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se pudo iniciar el pago con Webpay.");
        }
    }

    public Resultado confirmar(String token) {
        var transaccion = exigirIntegracion();
        try {
            var r = transaccion.commit(token);
            return new Resultado(r.getBuyOrder(), r.getSessionId(), r.getAmount(), r.getStatus(),
                    r.getResponseCode(), r.getAuthorizationCode());
        } catch (IOException | TransactionCommitException fallo) {
            return consultar(token);
        }
    }

    public Resultado consultar(String token) {
        var transaccion = exigirIntegracion();
        try {
            var r = transaccion.status(token);
            return new Resultado(r.getBuyOrder(), r.getSessionId(), r.getAmount(), r.getStatus(),
                    r.getResponseCode(), r.getAuthorizationCode());
        } catch (IOException | TransactionStatusException fallo) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Webpay no pudo verificar el estado del pago. Intenta consultarlo nuevamente.");
        }
    }

    private WebpayPlus.Transaction exigirIntegracion() {
        if (!habilitado()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Webpay de integración no está configurado.");
        return transacciones;
    }

    static boolean urlSandbox(String url) {
        if (url == null) return false;
        try {
            URI destino = URI.create(url);
            return "https".equals(destino.getScheme()) && "webpay3gint.transbank.cl".equals(destino.getHost())
                    && destino.getUserInfo() == null && destino.getPort() == -1;
        } catch (IllegalArgumentException invalida) {
            return false;
        }
    }

    public record Checkout(String url, String token) {}

    public record Resultado(String orden, String sesion, double monto, String estado, int codigo, String autorizacion) {}
}
