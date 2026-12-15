package cl.nutrivida.backend_nutrivida.model;

import jakarta.persistence.*;

@Entity
@Table(name = "CATEGORIA_SERVICIO")
public class Categoria {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_CATEGORIA")
    private Long id;
    @Column(nullable = false, length = 80)
    private String nombre;
    @Column(nullable = false, length = 1)
    private Character activo = 'S';

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre.trim(); }
    public Character getActivo() { return activo; }
    public void setActivo(Character activo) { this.activo = activo; }
}
