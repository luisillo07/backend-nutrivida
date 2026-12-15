package cl.nutrivida.backend_nutrivida.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(title = "NutriVida API", version = "1.0",
        description = "Inicia sesión y pega el token recibido en Authorize. ADMIN, NUTRICIONISTA y USUARIO pueden "
                + "gestionar su propio perfil. ADMIN gestiona cuentas, catálogo y asignaciones. "
                + "El contenido clínico se limita al paciente y a su nutricionista asignado."))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {}
