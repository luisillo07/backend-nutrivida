package cl.nutrivida.backend_nutrivida.dto;

import cl.nutrivida.backend_nutrivida.model.Nutricionista;
import cl.nutrivida.backend_nutrivida.model.Categoria;
import cl.nutrivida.backend_nutrivida.model.Servicio;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

public final class CatalogoContratos {
    private CatalogoContratos() {}

    public record DatosServicio(
            @NotBlank @Size(max = 20) @Pattern(regexp = "[A-Za-z0-9_-]+") String codigo,
            @Size(max = 80) String tipo,
            @NotBlank @Size(max = 200) String nombre,
            @NotBlank @Size(max = 30) String duracion,
            @NotBlank @Size(max = 80) String modalidad,
            @NotBlank @Size(max = 80) String profesional,
            @NotNull @DecimalMin("0") @Digits(integer = 12, fraction = 0) BigDecimal precio,
            @NotBlank @Size(max = 2000) String descripcion,
            @NotNull @Pattern(regexp = "[SN]") String activo,
            @Positive Long idCategoria, Boolean destacado,
            @DecimalMin("0") @Digits(integer = 12, fraction = 0) BigDecimal precioOferta,
            @Min(0) @Max(10000) Integer umbralCritico) {}

    public record DatosCategoria(@NotBlank @Size(max = 80) String nombre,
                                 @NotBlank @Pattern(regexp = "[SN]") String activo) {}

    public record CategoriaPublica(Long id, String nombre, Character activo) {
        public static CategoriaPublica de(Categoria c) {
            return new CategoriaPublica(c.getId(), c.getNombre(), c.getActivo());
        }
    }

    public record ServicioPublico(Long id, String codigo, String tipo, String nombre, String duracion,
                                  String modalidad, String profesional, BigDecimal precio,
                                  String descripcion, Character activo, CategoriaPublica categoria,
                                  Boolean destacado, BigDecimal precioOferta, Integer umbralCritico,
                                  Integer cuposProximos, Boolean disponibilidadCritica) {
        public static ServicioPublico de(Servicio s) {
            return de(s, null);
        }

        public static ServicioPublico de(Servicio s, Integer cupos) {
            if (s.getActivo() != 'S' && cupos != null) cupos = 0;
            return new ServicioPublico(s.getId(), s.getCodigo(), s.getTipo(), s.getNombre(),
                    s.getDuracion(), s.getModalidad(), s.getProfesional(), s.getPrecio(), s.getDescripcion(),
                    s.getActivo(), CategoriaPublica.de(s.getCategoria()), s.getDestacado() == 'S',
                    s.getPrecioOferta(), s.getUmbralCritico(), cupos, cupos == null ? null : cupos <= s.getUmbralCritico());
        }
    }

    public record DatosNutricionista(
            @NotBlank @Size(max = 20) @Pattern(regexp = "[A-Za-z0-9_-]+") String codigo,
            @NotBlank @Size(max = 200) String nombre,
            @NotBlank @Size(max = 300) String especialidad,
            @NotBlank @Size(max = 100) String diasAtencion,
            @NotEmpty @Size(max = 7) List<@NotNull @Min(0) @Max(6) Integer> diasSemana,
            @NotNull @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]") String horaInicio,
            @NotNull @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]") String horaFin,
            @NotBlank @Size(max = 2000) String descripcion,
            @NotBlank @Size(max = 500) String imagen,
            @NotNull @Pattern(regexp = "[SN]") String activo) {}

    public record NutricionistaPublico(Long id, String codigo, String nombre, String especialidad,
                                      String diasAtencion, List<Integer> diasSemana, String horaInicio,
                                      String horaFin, String descripcion, String imagen, Character activo) {
        public static NutricionistaPublico de(Nutricionista n) {
            return new NutricionistaPublico(n.getId(), n.getCodigo(), n.getNombre(), n.getEspecialidad(),
                    n.getDiasAtencion(), Arrays.stream(n.getDiasSemana().split(",")).map(Integer::valueOf).toList(),
                    n.getHoraInicio(), n.getHoraFin(), n.getDescripcion(), n.getImagen(), n.getActivo());
        }
    }
}
