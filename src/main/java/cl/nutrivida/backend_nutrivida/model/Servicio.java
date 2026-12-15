package cl.nutrivida.backend_nutrivida.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "SERVICIO")
public class Servicio {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_SERVICIO")
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 80)
    private String tipo;

    @Column(nullable = false, length = 200)
    private String nombre;

    @Column(nullable = false, length = 30)
    private String duracion;

    @Column(nullable = false, length = 80)
    private String modalidad;

    @Column(nullable = false, length = 80)
    private String profesional;

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal precio;

    @Column(nullable = false, length = 2000)
    private String descripcion;

    @Column(nullable = false, length = 1)
    private Character activo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_CATEGORIA", nullable = false)
    private Categoria categoria;
    @Column(nullable = false, length = 1)
    private Character destacado = 'N';
    @Column(name = "PRECIO_OFERTA", precision = 12, scale = 0)
    private BigDecimal precioOferta;
    @Column(name = "UMBRAL_CRITICO", nullable = false)
    private Integer umbralCritico = 3;

    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
    public Character getDestacado() { return destacado; }
    public void setDestacado(Character destacado) { this.destacado = destacado; }
    public BigDecimal getPrecioOferta() { return precioOferta; }
    public void setPrecioOferta(BigDecimal precioOferta) { this.precioOferta = precioOferta; }
    public Integer getUmbralCritico() { return umbralCritico; }
    public void setUmbralCritico(Integer umbralCritico) { this.umbralCritico = umbralCritico; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDuracion() { return duracion; }
    public void setDuracion(String duracion) { this.duracion = duracion; }
    public String getModalidad() { return modalidad; }
    public void setModalidad(String modalidad) { this.modalidad = modalidad; }
    public String getProfesional() { return profesional; }
    public void setProfesional(String profesional) { this.profesional = profesional; }
    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Character getActivo() { return activo; }
    public void setActivo(Character activo) { this.activo = activo; }
}
