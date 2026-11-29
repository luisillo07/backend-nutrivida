# NutriVida API

Backend Java 21, Spring Boot, Spring Security, JPA y Oracle Autonomous Database. El cliente React se encuentra en [NutriVidaReact](https://github.com/luisillo07/NutriVidaReact), rama `prueba`.

## Ejecutar localmente

1. Trabaja en la rama `prueba` de ambos repositorios. Requiere un **JDK 21**, Maven (o el wrapper incluido), Node.js 24 y npm para React.
2. Revisa y ejecuta manualmente [sql/01_catalogo_citas.sql](sql/01_catalogo_citas.sql) en el esquema Oracle existente, antes de iniciar Spring. Crea el catálogo original, las citas y el bloqueo transaccional de agenda. La aplicación no ejecuta este script ni modifica `USUARIO`.
3. Carga las variables privadas y la conexión a tu wallet local como se indica debajo; conserva las credenciales y `JWT_SECRET` existentes.
4. Desde la raíz del backend, compila sin ejecutar ni compilar pruebas:

```bash
java -version
javac -version
mvn -Dmaven.test.skip=true package
# En Windows también puedes usar .\mvnw.cmd "-Dmaven.test.skip=true" package
```

La prueba de contexto y la prueba HTTP de integración usan H2 aislado en memoria. Cubren autenticación, JWT vencido e inválido, permisos, registro público, las cinco operaciones del CRUD, BCrypt, desactivación y OpenAPI. El JAR de producción usa Oracle. H2 tiene alcance de prueba y queda fuera del JAR.

Carga las variables en el shell desde tu configuración privada antes de ejecutar el JAR:

| Variable | Uso |
| --- | --- |
| `DB_USERNAME` | Usuario de Oracle con acceso al esquema de NutriVida |
| `DB_PASSWORD` | Contraseña de ese usuario de Oracle |
| `JWT_SECRET` | Clave Base64 de al menos 32 bytes decodificados. Reutiliza la clave del entorno si corresponde |
| `SPRING_DATASOURCE_URL` | Opcional. Reemplaza la URL predeterminada `jdbc:oracle:thin:@nutrivida_low?TNS_ADMIN=/home/ubuntu/oracle` |
| `SERVER_ADDRESS` / `SERVER_PORT` | Opcional. Para EC2, usa loopback y el puerto elegido en la guía |

```bash
java -jar target/backend-nutrivida-0.0.1-SNAPSHOT.jar --server.address=127.0.0.1 --server.port=8081
curl -fsS http://127.0.0.1:8081/api/v1/estado
```

Mantén el wallet en el servidor y verifica permisos de lectura para el usuario que ejecuta Java. Hibernate valida el esquema existente con `ddl-auto=validate`. Esta rama conserva la tabla `USUARIO`, su identidad, el correo único y el valor por defecto de `FECHA_CREACION`. Las nuevas tablas requieren el script indicado; Hibernate únicamente valida el esquema. No se cambia la configuración de infraestructura. Para uso local, `SPRING_DATASOURCE_URL` debe apuntar al alias y la carpeta del wallet ya instalado en tu equipo; la ruta predeterminada corresponde al servidor AWS.

5. Abre [Swagger local](http://localhost:8081/swagger-ui/index.html). El JSON OpenAPI está en http://localhost:8081/v3/api-docs. El puerto 8081 se fija solo mediante el comando local anterior.
6. En otra terminal inicia [NutriVidaReact](https://github.com/luisillo07/NutriVidaReact/tree/prueba): `npm ci` y `npm run dev`. Abre http://localhost:5173. Su proxy usa `http://localhost:8081`; si cambias el puerto del backend, ajusta `NUTRIVIDA_BACKEND` al iniciar Vite.

## Contrato HTTP

| Método y ruta | Acceso | Datos y resultado |
| --- | --- | --- |
| `GET /api/v1/estado` | Público | `200` con estado de la aplicación |
| `POST /api/v1/auth/login` | Público | `correo`, `contrasena`. `200` con `token`, `tipo: "Bearer"` y `usuario: { id, nombre, apellido, correo, rol }`. `400` por datos inválidos, `401` por credenciales rechazadas |
| `POST /api/v1/auth/registro` | Público | `nombre`, `apellido`, `correo`, `contrasena`. `201` con usuario activo y rol fijo `USUARIO`. `400` por validación, `409` por correo existente |
| `GET /api/v1/auth/sesion` | `ADMIN` o `USUARIO` activos | `200` con el perfil actual |
| `GET /api/v1/usuarios` | `ADMIN` | `200` con cuentas activas e inactivas |
| `GET /api/v1/usuarios/{id}` | `ADMIN` | `200` con el usuario o `404` si no existe |
| `POST /api/v1/usuarios` | `ADMIN` | Mismos campos que registro. `201`, `400` o `409` |
| `PUT /api/v1/usuarios/{id}` | `ADMIN` | `nombre`, `apellido`. `200`, `400` por datos o ID inválidos, `404` si no existe |
| `DELETE /api/v1/usuarios/{id}` | `ADMIN` | `200` al desactivar (`ACTIVO=N`), `404` si no existe o `409` si es la cuenta del administrador actual |

Usa `Authorization: Bearer <token>` en las operaciones protegidas. La API devuelve `401` ante token ausente, inválido o vencido y ante cuenta inactiva. Devuelve `403` cuando hay sesión válida y falta el rol exigido. El ID del CRUD está en `idUsuario`; el del perfil en `id`. Las respuestas públicas omiten `contrasenaHash`. La contraseña de alta requiere al menos 8 caracteres y hasta 72 bytes en UTF-8. La desactivación conserva la fila y el correo reservado.

Swagger está en `/swagger-ui.html` y el documento OpenAPI en `/v3/api-docs`. Ejecuta el login desde Swagger, copia el campo `token`, pégalo en **Authorize → bearerAuth** y ejecuta **Usuarios → GET /api/v1/usuarios**. Pega el valor sin añadir el prefijo `Bearer`; Swagger agrega el encabezado.

## Recorrido del código

- `config/JwtConfig.java` firma y verifica JWT con HS256. Valida el emisor `nutrivida` y el tiempo de expiración. `config/SecurityConfig.java` establece la cadena sin sesión de servidor y consulta la cuenta y su rol vigente con JPA al aceptar un JWT.
- `controller/AuthController.java` y `controller/UsuarioController.java` exponen y documentan los endpoints HTTP. `dto/Contratos.java` valida cuerpos y define los campos serializados. `config/OpenApiConfig.java` registra el esquema Bearer.
- `service/AuthService.java` valida la contraseña con BCrypt y emite un JWT de 30 minutos. `service/UsuarioService.java` valida altas, fija el rol y ejecuta las operaciones sobre los usuarios. `model/Usuario.java` mapea la tabla y excluye el hash de la serialización.
- `repository/UsuarioRepository.java` ofrece las operaciones JPA que usan los servicios para leer y escribir en Oracle. El recorrido es React → Axios → Spring Security → Controller → Service → Repository → JPA → Oracle.

Consulta [la instalación manual en EC2](deploy/EC2.md) y [el guion de la demostración](deploy/GUIA-DEMO.md).
