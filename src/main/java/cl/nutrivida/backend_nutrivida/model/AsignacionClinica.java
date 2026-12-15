package cl.nutrivida.backend_nutrivida.model;

import jakarta.persistence.*;

@Entity
@Table(name = "PACIENTE_NUTRICIONISTA")
public class AsignacionClinica {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_ASIGNACION")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_PACIENTE", nullable = false, updatable = false)
    private Usuario paciente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_NUTRICIONISTA", nullable = false, updatable = false)
    private Nutricionista nutricionista;

    @Column(nullable = false, length = 1)
    private Character activo = 'S';
    @Column(length = 2000)
    private String antecedentes;
    @Column(length = 2000)
    private String observaciones;

    protected AsignacionClinica() {}

    public AsignacionClinica(Usuario paciente, Nutricionista nutricionista) {
        this.paciente = paciente;
        this.nutricionista = nutricionista;
    }

    public Long getId() { return id; }
    public Usuario getPaciente() { return paciente; }
    public Nutricionista getNutricionista() { return nutricionista; }
    public boolean estaActiva() { return activo == 'S'; }
    public void activar() { activo = 'S'; }
    public void revocar() { activo = 'N'; }
    public String getAntecedentes() { return antecedentes; }
    public String getObservaciones() { return observaciones; }

    public void actualizarFicha(String antecedentes, String observaciones) {
        this.antecedentes = antecedentes;
        this.observaciones = observaciones;
    }
}
