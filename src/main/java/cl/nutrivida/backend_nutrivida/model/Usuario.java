package cl.nutrivida.backend_nutrivida.model;

import java.time.LocalDateTime;
import java.util.regex.Pattern;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@DynamicUpdate
@Table (name = "USUARIO")
public class Usuario {
    public static final String ROLES_ADMITIDOS = "ADMIN|NUTRICIONISTA|USUARIO";
    private static final Pattern PATRON_ROL = Pattern.compile(ROLES_ADMITIDOS);
    
    @Id
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    @Column (name = "ID_USUARIO")
    private Long idUsuario;
    
    @Column(name = "NOMBRE", nullable = false)
    private String nombre;
    
    @Column(name = "APELLIDO", nullable = false)
    private String apellido;
    
    @Column(name = "CORREO", nullable = false, unique = true)
    private String correo;

    @Column(name = "CONTRASENA_HASH", nullable = false)
    @JsonIgnore
    private String contrasenaHash;

    @Column(name = "ROL", nullable = false)
    private String rol;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ID_NUTRICIONISTA", unique = true)
    @JsonIgnore
    private Nutricionista nutricionista;
    
    @Column(name = "ACTIVO", nullable = false, length = 1)
    private Character activo = 'S'; // Valor por defecto 'S' para activo
    
    @Column(name = "FECHA_CREACION", nullable = false, insertable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    public Long getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Long idUsuario) {
        this.idUsuario = idUsuario;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getContrasenaHash() {
        return contrasenaHash;
    }

    public void setContrasenaHash(String contrasenaHash) {
        this.contrasenaHash = contrasenaHash;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public boolean tieneRolValido() {
        return rol != null && PATRON_ROL.matcher(rol).matches();
    }

    public Nutricionista getNutricionista() {
        return nutricionista;
    }

    public void setNutricionista(Nutricionista nutricionista) {
        this.nutricionista = nutricionista;
    }

    public Character getActivo() {
        return activo;
    }

    public void setActivo(Character activo) {
        this.activo = activo;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }


    
}
