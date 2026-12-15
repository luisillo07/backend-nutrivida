package cl.nutrivida.backend_nutrivida.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "PAGO_RESERVA")
public class PagoReserva {
    public enum Estado { PENDIENTE, APROBADO, RECHAZADO, CANCELADO, REVISION }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_PAGO")
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_CITA", nullable = false, updatable = false)
    private Cita cita;
    @Column(nullable = false, unique = true, length = 26, updatable = false)
    private String orden;
    @Column(nullable = false, length = 61, updatable = false)
    private String sesion;
    @Column(nullable = false, unique = true, length = 64, updatable = false)
    private String token;
    @Column(name = "URL_WEBPAY", nullable = false, length = 255, updatable = false)
    private String urlWebpay;
    @Column(nullable = false, precision = 12, scale = 0, updatable = false)
    private BigDecimal monto;
    @Column(nullable = false, length = 16)
    @Enumerated(EnumType.STRING)
    private Estado estado = Estado.PENDIENTE;
    @Column(name = "CREADO_EN", nullable = false, updatable = false)
    private LocalDateTime creadoEn;
    @Column(name = "RESUELTO_EN")
    private LocalDateTime resueltoEn;
    @Column(name = "ESTADO_WEBPAY", length = 32)
    private String estadoWebpay;
    @Column(name = "CODIGO_RESPUESTA")
    private Integer codigoRespuesta;
    @Column(name = "AUTORIZACION", length = 16)
    private String autorizacion;

    protected PagoReserva() {}

    public PagoReserva(Cita cita, BigDecimal monto, LocalDateTime creadoEn) {
        this.cita = cita;
        this.monto = monto;
        this.creadoEn = creadoEn;
        orden = "NV-" + UUID.randomUUID().toString().replace("-", "").substring(0, 22);
        sesion = UUID.randomUUID().toString();
    }

    public void registrarCheckout(String token, String url) {
        this.token = token;
        this.urlWebpay = url;
    }

    public void registrarResultado(Estado estado, String estadoWebpay, int codigo, String autorizacion, LocalDateTime ahora) {
        this.estado = estado;
        this.estadoWebpay = estadoWebpay;
        this.codigoRespuesta = codigo;
        this.autorizacion = estado == Estado.APROBADO ? autorizacion : null;
        resueltoEn = ahora;
    }

    public Cita getCita() { return cita; }
    public String getOrden() { return orden; }
    public String getSesion() { return sesion; }
    public String getToken() { return token; }
    public String getUrlWebpay() { return urlWebpay; }
    public BigDecimal getMonto() { return monto; }
    public Estado getEstado() { return estado; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
    public LocalDateTime getResueltoEn() { return resueltoEn; }
    public String getEstadoWebpay() { return estadoWebpay; }
    public Integer getCodigoRespuesta() { return codigoRespuesta; }
    public String getAutorizacion() { return autorizacion; }
}
