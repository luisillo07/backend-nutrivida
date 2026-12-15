# backend-nutrivida

Entrega final del **Examen Final Transversal (EFT) de Desarrollo Full Stack II · Duoc UC**.

API REST de NutriVida, una aplicación para una clínica nutricional de Temuco. Centraliza el catálogo, la agenda, la gestión clínica, la recepción de consultas y los pagos opcionales en Webpay Plus de integración. Persiste los datos en Oracle y aplica permisos por rol y pertenencia de cada recurso.

## Grupo 10

- Javier Espinoza
- Benjamín Neira
- Luis Laffertte

## Tecnologías y repositorios

Java 21, Spring Boot 4.1.2, Spring MVC, Spring Security, JWT HS256, BCrypt, Bean Validation, Spring Data JPA e Hibernate. Oracle Autonomous Database mediante JDBC y Oracle Wallet. Maven, Springdoc OpenAPI, SDK oficial Java de Transbank 6.2.1 y H2 para el perfil de pruebas.

- [backend-nutrivida · rama prueba](https://github.com/luisillo07/backend-nutrivida/tree/prueba)
- [NutriVidaReact · rama prueba](https://github.com/luisillo07/NutriVidaReact/tree/prueba) · React, Vite, Bootstrap y Axios.

## Funcionalidades y permisos

| Acceso | Funcionalidades |
| --- | --- |
| Público | Estado de la API, registro, login, consulta de catálogo y disponibilidad, envío de consultas de contacto. El blog y el mapa se sirven desde React. |
| Paciente · `USUARIO` | Reserva para su cuenta, consulta citas propias, reprograma y cancela citas según su estado. Accede a comprobantes, historial, recordatorios y seguimiento clínico propio. Puede iniciar y consultar el pago de una reserva propia. |
| Nutricionista · `NUTRICIONISTA` | Revisa su agenda y confirma o registra atención e inasistencia en las citas asignadas. Gestiona fichas, mediciones y planes de pacientes con una asignación clínica activa a su profesional. |
| Administrador · `ADMIN` | Administra cuentas, roles, servicios, categorías y profesionales. Asigna y revoca vínculos clínicos. Consulta reportes agregados y la bandeja de contacto. Puede reservar para su cuenta, revisar citas, cancelar y archivar las canceladas. |
| Roles autenticados | Consultan y editan su perfil propio. El comprobante de reserva y el historial se autorizan por titularidad, profesional de la cita o permiso administrativo. |

El registro público asigna `USUARIO`. La API valida el JWT, la cuenta activa y el rol vigente, y obtiene la identidad desde la sesión autenticada. Las fichas, mediciones y planes quedan restringidos al paciente y al nutricionista con la asignación correspondiente. Una reserva no crea esa asignación.

La agenda trabaja en bloques de 30 minutos. La reserva, confirmación y reprogramación comprueban el horario en una transacción, y devuelven `409` si hay superposición. Los recordatorios de citas confirmadas se generan una vez por minuto para las próximas 24 horas. Los reportes consultan Oracle y la tasa de inasistencia considera las citas atendidas e inasistidas.

## Requisitos y variables de entorno

- JDK 21 y Maven o el Maven Wrapper incluido. Para compilar se necesita acceso a las dependencias declaradas en `pom.xml`, o una caché que ya las contenga.
- Acceso a la base de datos Oracle compartida y previamente configurada, y a su Wallet desde el equipo o servidor que ejecuta Java.
- Para usar la interfaz, sigue el [README de NutriVidaReact](https://github.com/luisillo07/NutriVidaReact/blob/prueba/README.md).

Carga los valores en el entorno privado que inicia Java. Conserva las credenciales y la clave JWT del ambiente existente.

| Variable | Uso |
| --- | --- |
| `DB_USERNAME` | Usuario Oracle con acceso al esquema. |
| `DB_PASSWORD` | Contraseña del usuario Oracle. |
| `JWT_SECRET` | Clave de firma en Base64, de al menos 32 bytes una vez decodificada. |
| `SPRING_DATASOURCE_URL` | Opcional si la conexión predeterminada coincide con el entorno. El valor predeterminado apunta al alias `nutrivida_low` con Wallet en `/home/ubuntu/oracle`. |
| `SERVER_ADDRESS`, `SERVER_PORT` | Opcionales. Definen la dirección y puerto de escucha. Los ejemplos de esta guía usan loopback y 8081. |
| `NUTRIVIDA_WEBPAY_API_KEY` | Llave oficial de integración. Si está ausente, el pago queda deshabilitado y las reservas permanecen disponibles. |
| `NUTRIVIDA_WEBPAY_RETURN_URL` | Opcional. Por defecto, `http://localhost:8081/api/v1/pagos/webpay/retorno`. |
| `NUTRIVIDA_WEBPAY_FRONTEND_URL` | Opcional. Por defecto, `http://localhost:5173`, el origen al que vuelve el navegador. |

## Conexión a Oracle y Wallet

Mantén la Wallet fuera del repositorio. El usuario que ejecuta Java necesita permiso de lectura en su carpeta. Selecciona en `tnsnames.ora` el alias de la base compartida. Si la configuración predeterminada no coincide con tu entorno, establece `SPRING_DATASOURCE_URL` con una URL de la forma `jdbc:oracle:thin:@<alias>?TNS_ADMIN=<ruta-absoluta-wallet>`.

## Compilación y ejecución

Desde la raíz de `backend-nutrivida`, con la rama `prueba` seleccionada:

```bash
java -version
bash ./mvnw -Dmaven.test.skip=true package
```

En Windows, el equivalente es `.\mvnw.cmd "-Dmaven.test.skip=true" package`. Con las variables privadas cargadas y el esquema preparado:

```bash
java -jar target/backend-nutrivida-0.0.1-SNAPSHOT.jar --server.address=127.0.0.1 --server.port=8081
```

Verifica [`GET /api/v1/estado`](http://localhost:8081/api/v1/estado). Si Java corre en EC2, accede desde Windows mediante el túnel del alias `backend-nutrivida`. La [guía de entrega](docs/EFT-cierre.md) contiene los pasos de transferencia y comprobación de archivos.

Las pruebas Java se pueden ejecutar con `bash ./mvnw test` o `.\mvnw.cmd test` en Windows. El perfil de integración usa H2 y se ejecuta separado del esquema Oracle. En la revisión local de cierre, Maven no pudo resolver el POM padre de Spring Boot desde la caché. Los resultados de Vitest se documentan en el repositorio del frontend.

## Swagger y API

- [Swagger UI](http://localhost:8081/swagger-ui/index.html)
- [OpenAPI JSON](http://localhost:8081/v3/api-docs)

Ejecuta `POST /api/v1/auth/login` desde Swagger con una cuenta del ambiente. Copia el campo `token` y pégalo en **Authorize → bearerAuth**. Swagger añade el prefijo `Bearer`.

| Recursos bajo `/api/v1` | Alcance |
| --- | --- |
| `/auth`, `/usuarios` | Sesión, registro, perfil, cuentas y roles. |
| `/servicios`, `/categorias`, `/nutricionistas` | Catálogo, ofertas, disponibilidad y CRUD administrativo. |
| `/citas`, `/clinica`, `/recordatorios` | Agenda, historial, comprobantes, asignaciones y seguimiento. |
| `/reportes`, `/contacto` | Reportes agregados y recepción o consulta administrativa de mensajes. |
| `/pagos` | Inicio, retorno, verificación y consulta del pago. |

Consulta los contratos y permisos detallados en [Fases 2 a 4 del EFT](docs/EFT-fases-2-4.md) y [Cierre del EFT](docs/EFT-cierre.md#rutas-y-comportamiento).

## Webpay Plus en ambiente de pruebas

El SDK opera en modo de integración. El backend obtiene el importe del servicio y su oferta vigente, comprueba quién es titular de la reserva y valida con Transbank la orden, sesión, monto y resultado. Persiste la transacción y permite recuperar el comprobante de pago aprobado. Los datos de tarjeta se ingresan en Webpay y la aplicación conserva la opción de reservar sin pago.

Para la demostración, habilita la llave oficial de integración, mantén el túnel en 8081 y abre React en `http://localhost:5173`. Como paciente, crea una reserva con precio positivo y elige **Pagar reserva**. Usa una tarjeta de prueba, vuelve a React y consulta el estado o descarga el comprobante. El retorno por defecto pasa por el navegador y el túnel. Si la pasarela rechaza la URL local, configura una URL HTTPS ya habilitada para el mismo endpoint. [Guía de demostración](docs/EFT-cierre.md#demostración) · [Ambientes de Transbank](https://www.transbankdevelopers.cl/documentacion/como_empezar#ambientes)

## Material de entrega

| Material | Enlace |
| --- | --- |
| Google Drive | Pendiente de agregar |
| Video de defensa | Pendiente de agregar |
