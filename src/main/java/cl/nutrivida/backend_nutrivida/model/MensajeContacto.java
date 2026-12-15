package cl.nutrivida.backend_nutrivida.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "MENSAJE_CONTACTO")
public class MensajeContacto {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_MENSAJE")
    private Long id;
    @Column(nullable = false, length = 120)
    private String nombre;
    @Column(nullable = false, length = 254)
    private String correo;
    @Column(nullable = false, length = 20)
    private String telefono;
    @Column(nullable = false, length = 1500)
    private String mensaje;
    @Column(name = "RECIBIDO_EN", nullable = false)
    private LocalDateTime recibidoEn;

    protected MensajeContacto() {}

    public MensajeContacto(String nombre, String correo, String telefono, String mensaje, LocalDateTime recibidoEn) {
        this.nombre = nombre.trim();
        this.correo = correo.trim();
        this.telefono = telefono.trim();
        this.mensaje = mensaje.trim();
        this.recibidoEn = recibidoEn;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getCorreo() { return correo; }
    public String getTelefono() { return telefono; }
    public String getMensaje() { return mensaje; }
    public LocalDateTime getRecibidoEn() { return recibidoEn; }
}
