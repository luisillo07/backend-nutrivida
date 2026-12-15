package cl.nutrivida.backend_nutrivida.controller;

import cl.nutrivida.backend_nutrivida.service.PagoService;
import cl.nutrivida.backend_nutrivida.service.PagoService.InicioPago;
import cl.nutrivida.backend_nutrivida.service.PagoService.Resumen;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.Positive;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.net.URI;

@RestController
@Validated
@RequestMapping("/api/v1/pagos")
public class PagoController {
    private final PagoService pagos;
    private final URI frontend;

    public PagoController(PagoService pagos, @Value("${NUTRIVIDA_WEBPAY_FRONTEND_URL:http://localhost:5173}") String frontend) {
        this.pagos = pagos;
        this.frontend = URI.create(frontend);
    }

    @GetMapping("/reservas/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Consultar pago y comprobante de una reserva propia")
    public Resumen detalle(@PathVariable @Positive Long id, Authentication auth) {
        return pagos.detalle(id, Long.valueOf(auth.getName()));
    }

    @PostMapping("/reservas/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Iniciar Webpay Plus en integración con el monto del servidor")
    public InicioPago iniciar(@PathVariable @Positive Long id, Authentication auth) {
        return pagos.iniciar(id, Long.valueOf(auth.getName()));
    }

    @PostMapping("/reservas/{id}/verificar")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Volver a consultar el estado real en Webpay de una reserva propia")
    public Resumen verificar(@PathVariable @Positive Long id, Authentication auth) {
        return pagos.verificarPropio(id, Long.valueOf(auth.getName()));
    }

    @RequestMapping(value = "/webpay/retorno", method = { RequestMethod.GET, RequestMethod.POST })
    @Operation(summary = "Retorno de navegador desde Webpay", description = "Valida el token y verifica con Transbank. Redirige a React sin exponer el token.")
    public ResponseEntity<Void> retorno(@RequestParam(value = "token_ws", required = false) String token,
                                       @RequestParam(value = "TBK_TOKEN", required = false) String tokenAborto,
                                       @RequestParam(value = "TBK_ORDEN_COMPRA", required = false) String orden,
                                       @RequestParam(value = "TBK_ID_SESION", required = false) String sesion) {
        Long id = pagos.procesarRetorno(token, tokenAborto, orden, sesion);
        String camino = id == null ? "/pago/retorno" : "/citas/" + id + "/pago";
        return ResponseEntity.status(HttpStatus.SEE_OTHER).location(frontend.resolve(camino))
                .header("Referrer-Policy", "no-referrer").build();
    }
}
