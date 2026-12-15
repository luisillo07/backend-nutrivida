package cl.nutrivida.backend_nutrivida;

import cl.nutrivida.backend_nutrivida.model.Usuario;
import cl.nutrivida.backend_nutrivida.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class BackendNutrividaApplicationTests {

    @LocalServerPort private int port;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private PasswordEncoder encoder;
    @Autowired private ObjectMapper json;
    @Autowired private JwtEncoder jwtEncoder;

    private final HttpClient http = HttpClient.newHttpClient();
    private static final String CLAVE = java.util.UUID.randomUUID().toString();

    @DynamicPropertySource
    static void secretoDePrueba(DynamicPropertyRegistry propiedades) {
        byte[] clave = new byte[32];
        new SecureRandom().nextBytes(clave);
        String secreto = Base64.getEncoder().encodeToString(clave);
        propiedades.add("JWT_SECRET", () -> secreto);
    }

    @Test
    void contextLoads() {}

    @Test
    void loginPermisosCrudDesactivacionYSwagger() throws Exception {
        Usuario admin = new Usuario();
        admin.setNombre("Demo");
        admin.setApellido("Admin");
        admin.setCorreo("admin@example.test");
        admin.setRol("ADMIN");
        admin.setContrasenaHash(encoder.encode(CLAVE));
        admin = usuarios.saveAndFlush(admin);

        String base = "/api/v1/usuarios";
        assertThat(request("GET", base, null, null).statusCode()).isEqualTo(401);
        assertThat(request("GET", base, "token-invalido", null).statusCode()).isEqualTo(401);

        Instant pasado = Instant.now().minusSeconds(120);
        var claims = JwtClaimsSet.builder().issuer("nutrivida").subject(admin.getIdUsuario().toString())
                .issuedAt(pasado.minusSeconds(1800)).expiresAt(pasado).build();
        String vencido = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        assertThat(request("GET", base, vencido, null).statusCode()).isEqualTo(401);

        assertThat(request("POST", "/api/v1/auth/login", null,
                Map.of("correo", admin.getCorreo(), "contrasena", "incorrecta")).statusCode()).isEqualTo(401);
        String adminToken = token(admin.getCorreo(), "ADMIN");
        JsonNode perfil = cuerpo(request("GET", "/api/v1/auth/sesion", adminToken, null), 200);
        assertThat(perfil.path("id").asLong()).isEqualTo(admin.getIdUsuario());

        var registro = Map.of("nombre", "Registro", "apellido", "Público",
                "correo", "publico@example.test", "contrasena", CLAVE, "rol", "ADMIN");
        JsonNode registrado = cuerpo(request("POST", "/api/v1/auth/registro", null, registro), 201);
        assertThat(registrado.path("rol").asText()).isEqualTo("USUARIO");
        String usuarioToken = token("publico@example.test", "USUARIO");
        assertThat(request("GET", base, usuarioToken, null).statusCode()).isEqualTo(403);
        assertThat(request("GET", "/api/v1/reportes", usuarioToken, null).statusCode()).isEqualTo(403);
        assertThat(cuerpo(request("GET", "/api/v1/reportes", adminToken, null), 200).path("total").asLong()).isZero();
        assertThat(request("GET", "/api/v1/recordatorios", adminToken, null).statusCode()).isEqualTo(403);
        assertThat(cuerpo(request("GET", "/api/v1/recordatorios", usuarioToken, null), 200).size()).isZero();
        assertThat(request("GET", "/api/v1/pagos/reservas/1", adminToken, null).statusCode()).isEqualTo(403);
        assertThat(request("GET", "/api/v1/pagos/reservas/1", usuarioToken, null).statusCode()).isEqualTo(404);
        assertThat(request("POST", base, usuarioToken, registro).statusCode()).isEqualTo(403);

        var alta = Map.of("nombre", "Persona", "apellido", "Demo",
                "correo", "persona@example.test", "contrasena", CLAVE, "rol", "ADMIN");
        assertThat(request("POST", base, null, alta).statusCode()).isEqualTo(401);
        assertThat(request("POST", base, adminToken, Map.of()).statusCode()).isEqualTo(400);
        JsonNode creado = cuerpo(request("POST", base, adminToken, alta), 201);
        Long id = creado.path("idUsuario").asLong();
        assertThat(id).isPositive();
        assertThat(creado.path("rol").asText()).isEqualTo("USUARIO");
        assertThat(creado.has("contrasenaHash")).isFalse();
        assertThat(request("POST", base, adminToken, alta).statusCode()).isEqualTo(409);
        assertThat(usuarios.findById(id).orElseThrow().getContrasenaHash()).isNotEqualTo(CLAVE);
        assertThat(encoder.matches(CLAVE, usuarios.findById(id).orElseThrow().getContrasenaHash())).isTrue();

        JsonNode lista = cuerpo(request("GET", base, adminToken, null), 200);
        assertThat(lista.size()).isGreaterThanOrEqualTo(3);
        assertThat(lista.toString()).doesNotContain("contrasenaHash");
        String recurso = base + "/" + id;
        assertThat(cuerpo(request("GET", recurso, adminToken, null), 200).path("nombre").asText()).isEqualTo("Persona");
        assertThat(request("GET", base + "/999999", adminToken, null).statusCode()).isEqualTo(404);
        assertThat(request("PUT", recurso, usuarioToken, alta).statusCode()).isEqualTo(403);
        assertThat(request("DELETE", recurso, usuarioToken, null).statusCode()).isEqualTo(403);
        JsonNode editado = cuerpo(request("PUT", recurso, adminToken, Map.of(
                "nombre", "Nombre editado", "apellido", "Apellido editado", "rol", "ADMIN")), 200);
        assertThat(editado.path("nombre").asText()).isEqualTo("Nombre editado");
        assertThat(editado.path("rol").asText()).isEqualTo("USUARIO");
        assertThat(usuarios.findById(id).orElseThrow().getNombre()).isEqualTo("Nombre editado");

        String tokenPersona = token("persona@example.test", "USUARIO");
        assertThat(request("DELETE", base + "/" + admin.getIdUsuario(), adminToken, null).statusCode()).isEqualTo(409);
        assertThat(request("DELETE", recurso, adminToken, null).statusCode()).isEqualTo(200);
        assertThat(cuerpo(request("GET", recurso, adminToken, null), 200).path("activo").asText()).isEqualTo("N");
        assertThat(usuarios.findById(id).orElseThrow().getActivo()).isEqualTo('N');
        assertThat(request("GET", "/api/v1/auth/sesion", tokenPersona, null).statusCode()).isEqualTo(401);
        assertThat(request("POST", "/api/v1/auth/login", null,
                Map.of("correo", "persona@example.test", "contrasena", CLAVE)).statusCode()).isEqualTo(401);

        assertThat(request("GET", "/swagger-ui/index.html", null, null).statusCode()).isEqualTo(200);
        JsonNode spec = cuerpo(request("GET", "/v3/api-docs", null, null), 200);
        assertThat(spec.at("/components/securitySchemes/bearerAuth/scheme").asText()).isEqualTo("bearer");
        assertThat(spec.path("paths").path("/api/v1/auth/login").has("post")).isTrue();
        permisoSwagger(spec, base, "get");
        permisoSwagger(spec, base, "post");
        permisoSwagger(spec, base + "/{id}", "get");
        permisoSwagger(spec, base + "/{id}", "put");
        permisoSwagger(spec, base + "/{id}", "delete");
    }

    private void permisoSwagger(JsonNode spec, String ruta, String metodo) {
        JsonNode operacion = spec.path("paths").path(ruta).path(metodo);
        assertThat(operacion.path("security").path(0).has("bearerAuth")).isTrue();
        assertThat(operacion.path("responses").has("403")).isTrue();
    }

    private String token(String correo, String rol) throws Exception {
        JsonNode sesion = cuerpo(request("POST", "/api/v1/auth/login", null,
                Map.of("correo", correo, "contrasena", CLAVE)), 200);
        assertThat(sesion.path("usuario").path("rol").asText()).isEqualTo(rol);
        assertThat(sesion.path("tipo").asText()).isEqualTo("Bearer");
        assertThat(sesion.has("contrasenaHash")).isFalse();
        return sesion.path("token").asText();
    }

    private JsonNode cuerpo(HttpResponse<String> respuesta, int estado) throws Exception {
        assertThat(respuesta.statusCode()).as(respuesta.body()).isEqualTo(estado);
        return json.readTree(respuesta.body());
    }

    private HttpResponse<String> request(String metodo, String ruta, String token, Object datos) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + ruta));
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (datos != null) {
            request.header("Content-Type", "application/json");
            request.method(metodo, HttpRequest.BodyPublishers.ofString(json.writeValueAsString(datos)));
        } else {
            request.method(metodo, HttpRequest.BodyPublishers.noBody());
        }
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
