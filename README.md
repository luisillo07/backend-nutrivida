
# NutriVida - Backend

API REST desarrollada para NutriVida, una plataforma de gestión nutricional que permite administrar usuarios, servicios, reservas, seguimiento clínico y pagos en línea.

Proyecto desarrollado para el Examen Final Transversal (EFT) de Desarrollo Full Stack II - Duoc UC.

## Integrantes - Grupo 10

- Javier Espinoza
- Benjamín Neira
- Luis Laffertte

## Tecnologías utilizadas

- Java 21
- Spring Boot
- Spring Security
- Spring Data JPA e Hibernate
- Oracle Autonomous Database
- JWT y BCrypt
- Maven
- Swagger / OpenAPI
- Transbank Webpay Plus (Sandbox)
- Amazon Web Services (EC2)

## Funcionalidades principales

- Registro y autenticación de usuarios mediante JWT.
- Control de acceso según roles y permisos.
- Administración de usuarios, servicios y categorías.
- Reserva, confirmación, reprogramación y cancelación de citas.
- Gestión de fichas clínicas y seguimiento nutricional.
- Historial y comprobantes de reservas.
- Recordatorios de citas.
- Reportes administrativos.
- Integración de pagos mediante Webpay Plus.

## Requisitos

- JDK 21.
- Maven o Maven Wrapper.
- Base de datos Oracle configurada.
- Oracle Wallet.
- Variables de entorno correspondientes.

## Variables de entorno

| Variable | Descripción |
| --- | --- |
| `DB_USERNAME` | Usuario de Oracle. |
| `DB_PASSWORD` | Contraseña de Oracle. |
| `JWT_SECRET` | Clave de firma JWT en Base64. |
| `SPRING_DATASOURCE_URL` | URL de conexión a Oracle. |
| `NUTRIVIDA_WEBPAY_API_KEY` | Llave de integración de Webpay. |
| `NUTRIVIDA_WEBPAY_RETURN_URL` | URL de retorno del pago. |
| `NUTRIVIDA_WEBPAY_FRONTEND_URL` | URL del frontend. |

Las credenciales y los archivos de Oracle Wallet deben mantenerse fuera del repositorio.

## Instalación y ejecución

Clonar el repositorio:

```bash
git clone -b prueba https://github.com/luisillo07/backend-nutrivida.git
cd backend-nutrivida
```

Configurar las variables de entorno y ejecutar:

### Windows

```powershell
.\mvnw.cmd spring-boot:run
```

### Linux

```bash
./mvnw spring-boot:run
```

## Documentación de la API

Swagger permite consultar y probar los endpoints disponibles.

- Swagger UI: http://localhost:8081/swagger-ui/index.html
- OpenAPI: http://localhost:8081/v3/api-docs

Los endpoints protegidos requieren autenticación mediante un token JWT obtenido desde `/api/v1/auth/login`.

## Seguridad

La aplicación utiliza Spring Security, JWT y BCrypt para proteger las cuentas y restringir el acceso a los recursos según el rol y la titularidad de los datos.

## Pagos

La integración con Transbank Webpay Plus funciona en ambiente de pruebas (Sandbox). No realiza cobros reales.

## Pruebas

Las pruebas del backend pueden ejecutarse mediante Maven:

```bash
./mvnw test
```

## Repositorios y documentación

- [Frontend - NutriVidaReact](https://github.com/luisillo07/NutriVidaReact/tree/prueba)
- [Backend - NutriVida](https://github.com/luisillo07/backend-nutrivida/tree/prueba)
- [Documentación del proyecto](https://drive.google.com/drive/folders/12_JQH7DPRTeXOF1_4YPEE1JQZkvM2jN6?usp=drive_link)
- [Video de presentación EFT](https://drive.google.com/file/d/1EC6fridwt4YQhdM7lVRjPdM7Wqx-UaN4/view?usp=sharing)
