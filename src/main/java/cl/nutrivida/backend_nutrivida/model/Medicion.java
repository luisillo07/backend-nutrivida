package cl.nutrivida.backend_nutrivida.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "MEDICION")
public class Medicion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_MEDICION")
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_ASIGNACION", nullable = false, updatable = false)
    private AsignacionClinica asignacion;
    @Column(nullable = false)
    private LocalDate fecha;
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal peso;
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal altura;
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal cintura;
    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal imc;

    protected Medicion() {}

    public Medicion(AsignacionClinica asignacion, LocalDate fecha, BigDecimal peso,
                    BigDecimal altura, BigDecimal cintura, BigDecimal imc) {
        this.asignacion = asignacion;
        this.fecha = fecha;
        this.peso = peso;
        this.altura = altura;
        this.cintura = cintura;
        this.imc = imc;
    }

    public Long getId() { return id; }
    public LocalDate getFecha() { return fecha; }
    public BigDecimal getPeso() { return peso; }
    public BigDecimal getAltura() { return altura; }
    public BigDecimal getCintura() { return cintura; }
    public BigDecimal getImc() { return imc; }
}
