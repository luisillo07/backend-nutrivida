package cl.nutrivida.backend_nutrivida.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "CITA")
public class Cita {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_CITA")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_USUARIO", nullable = false, updatable = false)
    private Usuario paciente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_NUTRICIONISTA", nullable = false, updatable = false)
    private Nutricionista nutricionista;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_SERVICIO", nullable = false, updatable = false)
    private Servicio servicio;

    @Column(nullable = false, length = 200)
    private String nombre;

    @Column(nullable = false, length = 9)
    private String rut;

    @Column(nullable = false, length = 254)
    private String correo;

    @Column(nullable = false, length = 20)
    private String telefono;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false, length = 5)
    private String hora;

    @Column(nullable = false, length = 2000)
    private String motivo;

    @Column(name = "FECHA_SOLICITUD", nullable = false, updatable = false)
    private LocalDateTime fechaSolicitud;

    @Column(nullable = false, length = 16)
    private String estado;

    @Column(nullable = false, length = 1)
    private Character archivada = 'N';
    @Column(name = "SERVICIO_COMPROBANTE", nullable = false, updatable = false, length = 200)
    private String servicioComprobante;
    @Column(name = "PROFESIONAL_COMPROBANTE", nullable = false, updatable = false, length = 200)
    private String profesionalComprobante;

    public boolean estaArchivada() { return archivada == 'S'; }
    public void archivar() { archivada = 'S'; }
    public String getServicioComprobante() { return servicioComprobante; }
    public String getProfesionalComprobante() { return profesionalComprobante; }
    public void prepararComprobante() {
        servicioComprobante = servicio.getNombre();
        profesionalComprobante = nutricionista.getNombre();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Usuario getPaciente() { return paciente; }
    public void setPaciente(Usuario paciente) { this.paciente = paciente; }
    public Nutricionista getNutricionista() { return nutricionista; }
    public void setNutricionista(Nutricionista nutricionista) { this.nutricionista = nutricionista; }
    public Servicio getServicio() { return servicio; }
    public void setServicio(Servicio servicio) { this.servicio = servicio; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getRut() { return rut; }
    public void setRut(String rut) { this.rut = rut; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public String getHora() { return hora; }
    public void setHora(String hora) { this.hora = hora; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public LocalDateTime getFechaSolicitud() { return fechaSolicitud; }
    public void setFechaSolicitud(LocalDateTime fechaSolicitud) { this.fechaSolicitud = fechaSolicitud; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
