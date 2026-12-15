
package cl.nutrivida.backend_nutrivida.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import cl.nutrivida.backend_nutrivida.model.Usuario;
import cl.nutrivida.backend_nutrivida.repository.UsuarioRepository;
import java.util.List;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, UsuarioRepository usuarios) throws Exception {

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Usuario usuario = usuarios.findById(idUsuario(jwt.getSubject()))
                    .filter(cuenta -> Character.valueOf('S').equals(cuenta.getActivo()))
                    .filter(Usuario::tieneRolValido)
                    .orElseThrow(() -> new InvalidBearerTokenException("Cuenta no habilitada"));
            return List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol()));
        });

        http
            .csrf(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST,
                    "/api/v1/auth/registro",
                    "/api/v1/auth/login", "/api/v1/contacto"
                ).permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/pagos/webpay/retorno").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/pagos/webpay/retorno").permitAll()
                .requestMatchers("/api/v1/auth/sesion", "/api/v1/auth/perfil")
                    .hasAnyRole("ADMIN", "NUTRICIONISTA", "USUARIO")
                .requestMatchers(HttpMethod.GET,
                    "/api/v1/servicios", "/api/v1/servicios/**",
                    "/api/v1/nutricionistas", "/api/v1/nutricionistas/**",
                    "/api/v1/categorias", "/api/v1/categorias/**"
                ).permitAll()
                .requestMatchers(
                    "/api/v1/servicios", "/api/v1/servicios/**",
                    "/api/v1/nutricionistas", "/api/v1/nutricionistas/**",
                    "/api/v1/categorias", "/api/v1/categorias/**",
                    "/api/v1/citas/administracion",
                    "/api/v1/clinica/asignaciones", "/api/v1/clinica/asignaciones/**"
                ).hasRole("ADMIN")
                .requestMatchers("/api/v1/citas/agenda", "/api/v1/clinica/pacientes", "/api/v1/clinica/pacientes/**")
                    .hasRole("NUTRICIONISTA")
                .requestMatchers("/api/v1/clinica/seguimiento").hasRole("USUARIO")
                .requestMatchers("/api/v1/recordatorios").hasRole("USUARIO")
                .requestMatchers("/api/v1/pagos/**").hasRole("USUARIO")
                .requestMatchers("/api/v1/reportes", "/api/v1/contacto/mensajes").hasRole("ADMIN")
                .requestMatchers("/api/v1/citas", "/api/v1/citas/**").hasAnyRole("ADMIN", "USUARIO", "NUTRICIONISTA")
                .requestMatchers(
                    "/swagger-ui.html",
                    "/swagger-ui/**",
                    "/v3/api-docs/**",
                    "/api/v1/salud",
                    "/api/v1/estado"
                ).permitAll()
                .requestMatchers(
                    "/api/v1/usuarios",
                    "/api/v1/usuarios/**"
                ).hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth -> oauth
                .jwt(jwt -> jwt
                    .jwtAuthenticationConverter(converter)
                )
            );

        return http.build();
    }

    private Long idUsuario(String subject) {
        try {
            return Long.valueOf(subject);
        } catch (NumberFormatException ex) {
            throw new InvalidBearerTokenException("Identificador de usuario inválido");
        }
    }
}

