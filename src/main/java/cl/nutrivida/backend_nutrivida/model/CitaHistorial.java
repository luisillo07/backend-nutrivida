package cl.nutrivida.backend_nutrivida.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "CITA_HISTORIAL")
public class CitaHistorial {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_EVENTO")
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_CITA", nullable = false, updatable = false)
    private Cita cita;
    @Column(nullable = false, length = 20)
    private String accion;
    @Column(name = "REGISTRADO_EN", nullable = false)
    private LocalDateTime registradoEn;
    @Column(nullable = false)
    private LocalDate fecha;
    @Column(nullable = false, length = 5)
    private String hora;
    @Column(nullable = false, length = 16)
    private String estado;
    @Column(name = "ID_ACTOR")
    private Long idActor;

    protected CitaHistorial() {}

    public CitaHistorial(Cita cita, String accion, LocalDateTime registradoEn, Long idActor) {
        this.cita = cita;
        this.accion = accion;
        this.registradoEn = registradoEn;
        this.fecha = cita.getFecha();
        this.hora = cita.getHora();
        this.estado = cita.getEstado();
        this.idActor = idActor;
    }

    public Long getId() { return id; }
    public String getAccion() { return accion; }
    public LocalDateTime getRegistradoEn() { return registradoEn; }
    public LocalDate getFecha() { return fecha; }
    public String getHora() { return hora; }
    public String getEstado() { return estado; }
}
