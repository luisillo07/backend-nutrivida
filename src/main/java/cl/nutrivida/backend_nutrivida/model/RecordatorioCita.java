package cl.nutrivida.backend_nutrivida.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "RECORDATORIO_CITA")
public class RecordatorioCita {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_RECORDATORIO")
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_CITA", nullable = false, updatable = false)
    private Cita cita;
    @Column(name = "FECHA_CITA", nullable = false)
    private LocalDate fechaCita;
    @Column(name = "HORA_CITA", nullable = false, length = 5)
    private String horaCita;
    @Column(name = "GENERADO_EN", nullable = false)
    private LocalDateTime generadoEn;

    protected RecordatorioCita() {}

    public RecordatorioCita(Cita cita, LocalDateTime generadoEn) {
        this.cita = cita;
        fechaCita = cita.getFecha();
        horaCita = cita.getHora();
        this.generadoEn = generadoEn;
    }

    public Long getId() { return id; }
    public Cita getCita() { return cita; }
    public LocalDate getFechaCita() { return fechaCita; }
    public String getHoraCita() { return horaCita; }
    public LocalDateTime getGeneradoEn() { return generadoEn; }
}
