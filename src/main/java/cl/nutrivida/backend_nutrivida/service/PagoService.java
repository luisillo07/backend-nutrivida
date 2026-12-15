package cl.nutrivida.backend_nutrivida.service;

import cl.nutrivida.backend_nutrivida.model.Cita;
import cl.nutrivida.backend_nutrivida.model.PagoReserva;
import cl.nutrivida.backend_nutrivida.model.PagoReserva.Estado;
import cl.nutrivida.backend_nutrivida.repository.CitaRepository;
import cl.nutrivida.backend_nutrivida.repository.PagoReservaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

@Service
public class PagoService {
    private final CitaRepository citas;
    private final PagoReservaRepository pagos;
    private final WebpaySandbox webpay;

    public PagoService(CitaRepository citas, PagoReservaRepository pagos, WebpaySandbox webpay) {
        this.citas = citas;
        this.pagos = pagos;
        this.webpay = webpay;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('USUARIO')")
    public Resumen detalle(Long id, Long paciente) {
        Cita cita = citas.findByIdAndPaciente_IdUsuario(id, paciente).orElseThrow(PagoService::reservaNoEncontrada);
        return resumen(cita, pagos.findFirstByCita_IdOrderByIdDesc(id).orElse(null));
    }

    @Transactional
    @PreAuthorize("hasRole('USUARIO')")
    public InicioPago iniciar(Long id, Long paciente) {
        Cita cita = citas.bloquearPropiaParaPago(id, paciente).orElseThrow(PagoService::reservaNoEncontrada);
        var existente = pagos.findFirstByCita_IdOrderByIdDesc(id).orElse(null);
        var estado = resumen(cita, existente);
        if (!estado.habilitado()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Webpay de integración no está configurado.");
        }
        if (!estado.puedePagar()) throw new ResponseStatusException(HttpStatus.CONFLICT, "La reserva no admite iniciar otro pago.");
        if (existente != null && existente.getEstado() == Estado.PENDIENTE) return InicioPago.de(existente);

        var pago = new PagoReserva(cita, estado.montoVigente(), AgendaService.ahora());
        var checkout = webpay.crear(pago.getOrden(), pago.getSesion(), pago.getMonto());
        pago.registrarCheckout(checkout.token(), checkout.url());
        return InicioPago.de(pagos.saveAndFlush(pago));
    }

    @Transactional
    @PreAuthorize("hasRole('USUARIO')")
    public Resumen verificarPropio(Long id, Long paciente) {
        Cita cita = citas.findByIdAndPaciente_IdUsuario(id, paciente).orElseThrow(PagoService::reservaNoEncontrada);
        var ultimo = pagos.findFirstByCita_IdOrderByIdDesc(id).orElse(null);
        if (ultimo == null) return resumen(cita, null);
        var pago = pagos.findByOrden(ultimo.getOrden()).orElseThrow();
        if (consultaPendiente(pago)) registrar(pago, webpay.consultar(pago.getToken()), false);
        return resumen(cita, pago);
    }

    @Transactional
    public Long procesarRetorno(String token, String tokenAborto, String orden, String sesion) {
        boolean abortado = tokenAborto != null || token == null;
        if (abortado && (orden == null || sesion == null || orden.length() > 26 || sesion.length() > 61)) return null;
        if (token != null && tokenAborto != null && !token.equals(tokenAborto)) return null;
        String recibido = token != null ? token : tokenAborto;
        if (recibido != null && !recibido.matches("[A-Za-z0-9_-]{1,64}")) return null;
        var pago = (recibido == null ? pagos.findByOrden(orden) : pagos.findByToken(recibido)).orElse(null);
        if (pago == null || (orden != null && !pago.getOrden().equals(orden))
                || (sesion != null && !pago.getSesion().equals(sesion))) return null;
        if (consultaPendiente(pago)) {
            try {
                var resultado = abortado ? webpay.consultar(pago.getToken()) : webpay.confirmar(pago.getToken());
                registrar(pago, resultado, abortado);
            } catch (ResponseStatusException fallo) {
                if (fallo.getStatusCode() != HttpStatus.BAD_GATEWAY
                        && fallo.getStatusCode() != HttpStatus.SERVICE_UNAVAILABLE) throw fallo;
                // El titular podrá volver a consultar. El intento sigue bloqueando otro cobro.
            }
        }
        return pago.getCita().getId();
    }

    private static boolean consultaPendiente(PagoReserva pago) {
        return pago.getEstado() == Estado.PENDIENTE || pago.getEstado() == Estado.CANCELADO
                || pago.getEstado() == Estado.REVISION;
    }

    private void registrar(PagoReserva pago, WebpaySandbox.Resultado resultado, boolean abortado) {
        Estado estado = resolver(pago, resultado, abortado);
        if (estado == Estado.PENDIENTE) return;
        String estadoExterno = resultado.estado();
        if (estadoExterno != null && !estadoExterno.matches("[A-Z_]{1,32}")) estadoExterno = null;
        if (estado == pago.getEstado() && Objects.equals(estadoExterno, pago.getEstadoWebpay())
                && Objects.equals(resultado.codigo(), pago.getCodigoRespuesta())) return;
        String autorizacion = resultado.autorizacion();
        if (autorizacion != null && !autorizacion.matches("[A-Za-z0-9]{1,16}")) autorizacion = null;
        pago.registrarResultado(estado, estadoExterno, resultado.codigo(), autorizacion, AgendaService.ahora());
    }

    static Estado resolver(PagoReserva pago, WebpaySandbox.Resultado resultado, boolean abortado) {
        boolean coincide = Objects.equals(pago.getOrden(), resultado.orden())
                && Objects.equals(pago.getSesion(), resultado.sesion())
                && Double.compare(pago.getMonto().doubleValue(), resultado.monto()) == 0;
        if (!coincide) return Estado.REVISION;
        if ("AUTHORIZED".equals(resultado.estado()) && resultado.codigo() == 0) return Estado.APROBADO;
        if ("FAILED".equals(resultado.estado()) && resultado.codigo() != 0) {
            return abortado || pago.getEstado() == Estado.CANCELADO ? Estado.CANCELADO : Estado.RECHAZADO;
        }
        if ("INITIALIZED".equals(resultado.estado())) return abortado ? Estado.CANCELADO : Estado.PENDIENTE;
        return Estado.REVISION;
    }

    private Resumen resumen(Cita cita, PagoReserva pago) {
        var servicio = cita.getServicio();
        BigDecimal monto = servicio.getPrecioOferta() != null ? servicio.getPrecioOferta() : servicio.getPrecio();
        LocalDateTime ahora = AgendaService.ahora();
        boolean reservaPagable = List.of("Pendiente", "Confirmada").contains(cita.getEstado()) && servicio.getActivo() == 'S'
                && cita.getFecha().atTime(LocalTime.parse(cita.getHora())).isAfter(ahora);
        boolean nuevoIntento = pago == null || pago.getEstado() == Estado.RECHAZADO
                || (pago.getEstado() == Estado.CANCELADO && "FAILED".equals(pago.getEstadoWebpay()));
        boolean puedeRetomar = pago != null && pago.getEstado() == Estado.PENDIENTE
                && ahora.isBefore(pago.getCreadoEn().plusMinutes(5));
        return new Resumen(cita.getId(), cita.getServicioComprobante(), monto, webpay.habilitado(),
                webpay.habilitado() && reservaPagable && (puedeRetomar || (nuevoIntento && monto.signum() > 0)),
                pago == null ? null : Comprobante.de(pago));
    }

    private static ResponseStatusException reservaNoEncontrada() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró una reserva propia con ese identificador.");
    }

    public record InicioPago(String url, String token, BigDecimal monto) {
        static InicioPago de(PagoReserva pago) { return new InicioPago(pago.getUrlWebpay(), pago.getToken(), pago.getMonto()); }
    }

    public record Resumen(Long idCita, String servicio, BigDecimal montoVigente, boolean habilitado,
                          boolean puedePagar, Comprobante pago) {}

    public record Comprobante(String orden, BigDecimal monto, Estado estado, String autorizacion,
                              LocalDateTime creadoEn, LocalDateTime resueltoEn) {
        static Comprobante de(PagoReserva pago) {
            return new Comprobante(pago.getOrden(), pago.getMonto(), pago.getEstado(), pago.getAutorizacion(),
                    pago.getCreadoEn(), pago.getResueltoEn());
        }
    }
}
