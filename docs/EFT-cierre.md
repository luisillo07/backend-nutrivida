# NutriVida | Cierre del EFT

## Rutas y comportamiento

| Método y ruta | Acceso |
| --- | --- |
| `GET /api/v1/reportes?desde=AAAA-MM-DD&hasta=AAAA-MM-DD` | ADMIN. Agrupa citas por estado y nutricionista, incluidas las archivadas. La tasa divide inasistencias entre atendidas más inasistencias y queda sin valor cuando no hay resultados. La disponibilidad crítica es la vigente al consultar, independiente del rango histórico. |
| `GET /api/v1/recordatorios` | USUARIO. Devuelve solo recordatorios vigentes de citas propias confirmadas. |
| `POST /api/v1/contacto` | Público. Valida y registra una consulta general, y devuelve un folio. |
| `GET /api/v1/contacto/mensajes` | ADMIN. Devuelve las últimas 50 consultas generales. |
| `GET /api/v1/pagos/reservas/{id}` | USUARIO propietario. Estado persistido, importe vigente y datos del comprobante. |
| `POST /api/v1/pagos/reservas/{id}` | USUARIO propietario. Inicia o retoma el pago de integración con un importe calculado por el backend. |
| `POST /api/v1/pagos/reservas/{id}/verificar` | USUARIO propietario. Vuelve a consultar el estado en Transbank cuando el intento sigue abierto o requiere revisión. |
| `GET/POST /api/v1/pagos/webpay/retorno` | Retorno público desde el navegador. El servidor coteja el token, la orden, la sesión y el monto, y verifica el resultado con Transbank. React recibe una redirección sin el token. |

Spring comprueba las próximas 24 horas una vez por minuto y guarda un único recordatorio por cita, fecha y hora. La pantalla **Mis citas** vuelve a consultar cada minuto. Los recordatorios de citas canceladas, reprogramadas o pasadas quedan fuera de la vista. El mapa público muestra Temuco con el punto de vista existente. La dirección exacta de la clínica queda por confirmar.

El importe de Webpay es el precio de oferta vigente o, si no hay oferta, el precio normal. Una vez iniciado el intento, el importe queda fijado en su registro. Un resultado ambiguo bloquea un nuevo cobro. Si un pago abortado sigue inicializado en Webpay, se mantiene el bloqueo hasta que el proveedor confirme un rechazo definitivo. La cancelación de una reserva conserva el comprobante de un pago ya aprobado. El proyecto no incluye reembolsos.

## Configuración

La aplicación usa una base de datos Oracle compartida y previamente configurada. Las variables de conexión y la Wallet se describen en el [README del backend](../README.md#conexión-a-oracle-y-wallet).

| Variable nueva | Uso |
| --- | --- |
| `NUTRIVIDA_WEBPAY_API_KEY` | Llave publicada para el sandbox de Webpay Plus de captura simultánea. Si está ausente, se inhabilita el pago y las reservas continúan operativas. El código de comercio de integración viene fijado en el adaptador. |
| `NUTRIVIDA_WEBPAY_RETURN_URL` | Opcional. Predeterminado `http://localhost:8081/api/v1/pagos/webpay/retorno`. Lo visita el navegador mediante el túnel existente. |
| `NUTRIVIDA_WEBPAY_FRONTEND_URL` | Opcional. Predeterminado `http://localhost:5173`. Usar el mismo origen con el que se inició sesión para conservar el estado de React. |

Usar solamente la [llave y tarjetas publicadas para integración](https://www.transbankdevelopers.cl/documentacion/como_empezar#ambientes). El [SDK oficial Java 6.2.1](https://github.com/TransbankDevelopers/transbank-sdk-java/releases/tag/6.2.1) se configura en modo `TEST`. Se verifica que la redirección provenga del dominio de integración. La aplicación guarda monto, estados, orden, sesión, token y código de autorización. Los formularios de datos bancarios pertenecen a Webpay.

## Transferencia por tar y scp

El paquete contiene únicamente esta etapa del backend. El frontend y las pruebas quedan en Windows. En el servidor debe estar el código de las fases 1 a 4 en la rama `prueba`.

Desde PowerShell en el directorio `Fullstack`:

```powershell
$javaNutri = 'src/main/java/cl/nutrivida/backend_nutrivida'
$archivosNutri = @(
  'pom.xml'
  'README.md'
  'docs/EFT-cierre.md'
  "$javaNutri/BackendNutrividaApplication.java"
  "$javaNutri/config/SecurityConfig.java"
  "$javaNutri/controller/CatalogoCitasErrores.java"
  "$javaNutri/controller/ContactoController.java"
  "$javaNutri/controller/PagoController.java"
  "$javaNutri/controller/RecordatorioController.java"
  "$javaNutri/controller/ReporteController.java"
  "$javaNutri/model/MensajeContacto.java"
  "$javaNutri/model/PagoReserva.java"
  "$javaNutri/model/RecordatorioCita.java"
  "$javaNutri/repository/CitaRepository.java"
  "$javaNutri/repository/MensajeContactoRepository.java"
  "$javaNutri/repository/PagoReservaRepository.java"
  "$javaNutri/repository/RecordatorioRepository.java"
  "$javaNutri/service/PagoService.java"
  "$javaNutri/service/RecordatorioService.java"
  "$javaNutri/service/WebpaySandbox.java"
)
$tarNutri = Join-Path $env:TEMP 'nutrivida-cierre.tar'
tar.exe -cf $tarNutri -C .\backend-nutrivida @archivosNutri
if ($LASTEXITCODE -ne 0) { throw 'Error preparando el tar' }
tar.exe -tf $tarNutri
scp $tarNutri backend-nutrivida:/home/ubuntu/nutrivida-cierre.tar
ssh backend-nutrivida
```

En la terminal SSH, sustituir `RUTA_CONFIRMADA` por el directorio del backend. Si hace falta identificarlo, usar `find /home/ubuntu/nutrivida-prueba -maxdepth 4 -name .git -print -prune`. Revisar el estado de Git y los archivos con cambios propios, especialmente `SecurityConfig.java` y `CitaRepository.java`, antes de extraer.

```bash
cd RUTA_CONFIRMADA
git status --short --branch
git log -1 --oneline
paquete="$HOME/nutrivida-cierre.tar"
tar -tf "$paquete"

(
  set -e
  test "$(git branch --show-current)" = prueba
  tar -xf "$paquete" -C "$PWD"
  while IFS= read -r archivo; do
    test -s "$archivo" || { printf 'Falta %s\n' "$archivo"; exit 1; }
  done < <(tar -tf "$paquete")
  test -s src/main/java/cl/nutrivida/backend_nutrivida/controller/PagoController.java
  test -s src/main/java/cl/nutrivida/backend_nutrivida/service/RecordatorioService.java
  git diff --check
  bash ./mvnw -Dmaven.test.skip=true package
)
```

Tras compilar, reiniciar usando el procedimiento existente con la Wallet, credenciales y JWT vigentes. Si se usa el lanzamiento previo por terminal, con las variables habituales ya cargadas y el puerto libre:

```bash
read -rsp 'Llave oficial de integración Webpay: ' NUTRIVIDA_WEBPAY_API_KEY
printf '\n'
export NUTRIVIDA_WEBPAY_API_KEY
java -jar target/backend-nutrivida-0.0.1-SNAPSHOT.jar --server.port=8081
```

Desde Windows, con el túnel 8081 activo:

```powershell
curl.exe -fsS http://localhost:8081/api/v1/estado
Set-Location .\NutriVidaReact
npm ci
npm run test:coverage
npm run build
npm run dev -- --port 5173 --strictPort
```

Para ejecutar únicamente las pruebas nuevas de backend desde el repositorio local con dependencias Maven disponibles:

```powershell
.\mvnw.cmd "-Dtest=PagoServiceTest,RecordatorioServiceTest" test
```

## Demostración

1. Como ADMIN, abrir **Reportes**, cambiar el rango y mostrar los estados, la tasa, la distribución y la alerta crítica. Registrar una consulta general desde Contacto y comprobar su folio en **Consultas de contacto**.
2. Confirmar desde la agenda del nutricionista una cita propia del paciente dentro de las próximas 24 horas. Abrir **Mis citas** como paciente y esperar hasta un ciclo de un minuto. Comprobar que recargar conserva un recordatorio para ese bloque.
3. Como paciente y desde `http://localhost:5173`, reservar un servicio con precio positivo. Abrir **Pagar reserva** o **Pago Webpay** en Mis citas. Mostrar el monto y continuar a Webpay. Usar una tarjeta oficial de prueba y verificar que el navegador vuelve al túnel local y luego a React. En el resultado aprobado, descargar el comprobante o volver a consultarlo desde la misma cita. Demostrar rechazo y cancelación con otras reservas de prueba. Si la pasarela rechaza la URL local, usar una URL HTTPS de retorno ya habilitada que llegue al mismo endpoint, configurada mediante la variable opcional.

## ZIP de entrega

Desde PowerShell en el directorio `Fullstack`, empaqueta solo los elementos del siguiente listado. Conserva la Wallet y las credenciales fuera de los paquetes.

```powershell
tar.exe -a -cf .\backend-nutrivida-EFT.zip -C .\backend-nutrivida README.md pom.xml mvnw mvnw.cmd .gitignore .gitattributes .mvn/wrapper/maven-wrapper.properties src docs
tar.exe -a -cf .\NutriVidaReact-EFT.zip -C .\NutriVidaReact README.md package.json package-lock.json index.html vite.config.js .gitignore .oxlintrc.json src public
tar.exe -tf .\backend-nutrivida-EFT.zip
tar.exe -tf .\NutriVidaReact-EFT.zip
```

## Inventario de esta etapa

- Backend nuevo. Controladores `ContactoController`, `PagoController`, `RecordatorioController` y `ReporteController`. Modelos `MensajeContacto`, `PagoReserva` y `RecordatorioCita`. Repositorios `MensajeContactoRepository`, `PagoReservaRepository` y `RecordatorioRepository`. Servicios `PagoService`, `RecordatorioService` y `WebpaySandbox`. Pruebas `PagoServiceTest` y `RecordatorioServiceTest`.
- Backend modificado. `pom.xml`, `README.md`, `BackendNutrividaApplication.java`, `SecurityConfig.java`, `CatalogoCitasErrores.java` y `CitaRepository.java`. Las pruebas de integración se ejecutan en el contexto H2 y comprueban los permisos.
- Frontend nuevo. `src/data/blog.js`, `src/components/organisms/recordatorios_citas.jsx`, `src/pages/blog.jsx`, `mensajes_contacto.jsx`, `pago_reserva.jsx`, `pago_reserva.test.jsx`, `reportes.jsx` y `reportes.test.jsx` dentro de `src/pages`.
- Frontend modificado. `README.md`, `src/App.jsx`, `src/data/contacto.js`, molécula `tarjeta_cita.jsx`, organismos `footer.jsx`, `formulario_cita.jsx`, `formulario_contacto.jsx`, `navegacion.jsx` y páginas `contacto.jsx` y `mis_citas.jsx`.
