package cl.nutrivida.backend_nutrivida.model;

import jakarta.persistence.*;

@Entity
@Table(name = "NUTRICIONISTA")
public class Nutricionista {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_NUTRICIONISTA")
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 200)
    private String nombre;

    @Column(nullable = false, length = 300)
    private String especialidad;

    @Column(name = "DIAS_ATENCION", nullable = false, length = 100)
    private String diasAtencion;

    @Column(name = "DIAS_SEMANA", nullable = false, length = 13)
    private String diasSemana;

    @Column(name = "HORA_INICIO", nullable = false, length = 5)
    private String horaInicio;

    @Column(name = "HORA_FIN", nullable = false, length = 5)
    private String horaFin;

    @Column(nullable = false, length = 2000)
    private String descripcion;

    @Column(nullable = false, length = 500)
    private String imagen;

    @Column(nullable = false, length = 1)
    private Character activo;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEspecialidad() { return especialidad; }
    public void setEspecialidad(String especialidad) { this.especialidad = especialidad; }
    public String getDiasAtencion() { return diasAtencion; }
    public void setDiasAtencion(String diasAtencion) { this.diasAtencion = diasAtencion; }
    public String getDiasSemana() { return diasSemana; }
    public void setDiasSemana(String diasSemana) { this.diasSemana = diasSemana; }
    public String getHoraInicio() { return horaInicio; }
    public void setHoraInicio(String horaInicio) { this.horaInicio = horaInicio; }
    public String getHoraFin() { return horaFin; }
    public void setHoraFin(String horaFin) { this.horaFin = horaFin; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getImagen() { return imagen; }
    public void setImagen(String imagen) { this.imagen = imagen; }
    public Character getActivo() { return activo; }
    public void setActivo(Character activo) { this.activo = activo; }
}
