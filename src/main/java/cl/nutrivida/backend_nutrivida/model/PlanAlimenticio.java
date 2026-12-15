package cl.nutrivida.backend_nutrivida.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "PLAN_ALIMENTICIO")
public class PlanAlimenticio {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_PLAN")
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_ASIGNACION", nullable = false, updatable = false)
    private AsignacionClinica asignacion;
    @Column(nullable = false, length = 500)
    private String objetivo;
    @Column(nullable = false, length = 2000)
    private String indicaciones;
    @Column(name = "FECHA_INICIO", nullable = false)
    private LocalDate fechaInicio;
    @Column(name = "FECHA_FIN", nullable = false)
    private LocalDate fechaFin;

    protected PlanAlimenticio() {}

    public PlanAlimenticio(AsignacionClinica asignacion) { this.asignacion = asignacion; }

    public void actualizar(String objetivo, String indicaciones, LocalDate inicio, LocalDate fin) {
        this.objetivo = objetivo.trim();
        this.indicaciones = indicaciones.trim();
        this.fechaInicio = inicio;
        this.fechaFin = fin;
    }

    public Long getId() { return id; }
    public String getObjetivo() { return objetivo; }
    public String getIndicaciones() { return indicaciones; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }
}
