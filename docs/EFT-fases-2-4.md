# NutriVida | Fases 2 a 4 del EFT

## Contratos y autorización

Las rutas usan el prefijo `/api/v1`. La identidad se obtiene del JWT y los permisos se aplican en Spring Security y en los servicios.

| Método y ruta | Acceso y resultado |
| --- | --- |
| `GET /clinica/asignaciones` | ADMIN. Identificadores, nombres y estado de la asignación. |
| `PUT /clinica/asignaciones/{paciente}/{profesional}` | ADMIN. Asigna o reactiva el vínculo entre un paciente activo y un profesional con cuenta activa. |
| `DELETE /clinica/asignaciones/{paciente}/{profesional}` | ADMIN. Revoca el acceso profesional y conserva el expediente. |
| `GET /clinica/pacientes` | NUTRICIONISTA. Lista sus pacientes asignados. |
| `GET /clinica/pacientes/{paciente}` | NUTRICIONISTA. Consulta su ficha, mediciones y planes de una asignación activa. |
| `PUT /clinica/pacientes/{paciente}/ficha` | NUTRICIONISTA asignado. Actualiza `antecedentes` y `observaciones`. |
| `POST /clinica/pacientes/{paciente}/mediciones` | NUTRICIONISTA asignado. Registra `fecha`, `peso` en kg, `altura` y `cintura` en cm. El backend calcula IMC. |
| `POST /clinica/pacientes/{paciente}/planes`, `PUT /clinica/pacientes/{paciente}/planes/{plan}` | NUTRICIONISTA asignado. Guarda `objetivo`, `indicaciones`, `fechaInicio` y `fechaFin`. |
| `GET /clinica/seguimiento` | USUARIO. Consulta sus fichas, mediciones y planes, incluido su historial con asignaciones revocadas. |
| `GET /categorias`, `GET /categorias/{id}` | Público para categorías activas. ADMIN puede consultar inactivas con `incluirInactivos=true` en el listado. |
| `POST /categorias`, `PUT /categorias/{id}`, `DELETE /categorias/{id}` | ADMIN. Administra `nombre` y `activo`. La baja es lógica y requiere reasignar los servicios activos. |
| `GET /servicios`, `GET /servicios/{id}` | Catálogo público de activos. Incluye categoría, destacado, oferta, cupos próximos y alerta crítica. |
| `POST /servicios`, `PUT /servicios/{id}` | ADMIN. Agregan `idCategoria`, `destacado`, `precioOferta` y `umbralCritico` al contrato del servicio. |
| `GET /nutricionistas/{id}/disponibilidad?fecha=AAAA-MM-DD` | Público. Devuelve bloques disponibles de 30 minutos. Con Bearer, excluye también cruces de las reservas de la cuenta. |
| `GET /citas/agenda` | NUTRICIONISTA. Agenda del profesional vinculado a su cuenta. |
| `POST /citas` | USUARIO o ADMIN. El servidor determina el titular, nombre y correo desde la cuenta autenticada. |
| `PATCH /citas/{id}/estado` | El NUTRICIONISTA de la cita confirma y registra `Atendida` o `Inasistencia` a partir de la hora programada. El dueño o ADMIN cancela citas futuras. |
| `GET /citas/{id}/disponibilidad?fecha=AAAA-MM-DD`, `PUT /citas/{id}/reprogramacion` | USUARIO dueño. Consulta y cambia los bloques de su cita futura, excluyéndola del cálculo de ocupación. |
| `GET /citas/{id}/comprobante`, `GET /citas/{id}/historial` | USUARIO dueño, NUTRICIONISTA de la cita o ADMIN. Devuelven el comprobante y la bitácora persistentes. |
| `DELETE /citas/{id}` | ADMIN. Archiva una cancelada y conserva el comprobante y el historial. |

Una reserva no crea una asignación clínica. El administrador gestiona el vínculo desde **Asignaciones clínicas** y carece de acceso a fichas, mediciones y planes. Un profesional ve los registros de su propia asignación activa. Al revocarla se conserva la lectura del paciente. La agenda administrativa omite el motivo de consulta.

Los cupos de catálogo corresponden a los bloques libres de los profesionales activos desde hoy hasta los próximos seis días en la zona de Santiago. La agenda se comparte entre servicios. La alerta compara esos cupos con el umbral del servicio. Al reservar, reprogramar o confirmar se valida de nuevo bajo el bloqueo transaccional de Oracle. Los cruces generan HTTP 409.

El folio `NV-<idCita>` se deriva del identificador persistente. La reserva guarda los nombres de servicio y profesional que se usaron al emitir el comprobante. El estado y horario del comprobante corresponden a la reserva actual. La bitácora conserva los cambios registrados de la reserva.

## Preparación, transferencia y ejecución

Ejecutar estos comandos desde la terminal Windows del usuario que ya tiene acceso al alias SSH. Se transfieren los archivos de producción requeridos por estas fases. El destino debe contar con el código de fase 1 y acceso a la base de datos Oracle compartida y previamente configurada.

1. Desde Windows, localizar el repositorio remoto. Usar la ruta que contenga el `pom.xml` de `backend-nutrivida`.

   ```powershell
   ssh backend-nutrivida 'find /home/ubuntu/nutrivida-prueba -maxdepth 4 -name .git -print -prune'
   ```

2. Desde la carpeta Windows `Fullstack`, preparar el archivo de transferencia con esta lista explícita.

   ```powershell
   $javaNutri = 'src/main/java/cl/nutrivida/backend_nutrivida'
   $archivosNutri = @(
     'docs/EFT-fases-2-4.md'
     "$javaNutri/config/OpenApiConfig.java"
     "$javaNutri/config/SecurityConfig.java"
     "$javaNutri/controller/CatalogoCitasErrores.java"
     "$javaNutri/controller/CategoriaController.java"
     "$javaNutri/controller/CitaController.java"
     "$javaNutri/controller/ClinicaController.java"
     "$javaNutri/controller/NutricionistaController.java"
     "$javaNutri/controller/ServicioController.java"
     "$javaNutri/dto/CatalogoContratos.java"
     "$javaNutri/dto/CitaContratos.java"
     "$javaNutri/dto/ClinicaContratos.java"
     "$javaNutri/model/AsignacionClinica.java"
     "$javaNutri/model/Categoria.java"
     "$javaNutri/model/Cita.java"
     "$javaNutri/model/CitaHistorial.java"
     "$javaNutri/model/Medicion.java"
     "$javaNutri/model/PlanAlimenticio.java"
     "$javaNutri/model/Servicio.java"
     "$javaNutri/repository/AsignacionClinicaRepository.java"
     "$javaNutri/repository/CategoriaRepository.java"
     "$javaNutri/repository/CitaHistorialRepository.java"
     "$javaNutri/repository/CitaRepository.java"
     "$javaNutri/repository/MedicionRepository.java"
     "$javaNutri/repository/PlanAlimenticioRepository.java"
     "$javaNutri/repository/ServicioRepository.java"
     "$javaNutri/repository/UsuarioRepository.java"
     "$javaNutri/service/AgendaService.java"
     "$javaNutri/service/CatalogoService.java"
     "$javaNutri/service/CitaService.java"
     "$javaNutri/service/ClinicaService.java"
   )
   $paqueteNutri = Join-Path $env:TEMP 'nutrivida-fases-2-4.tar'
   tar.exe -cf $paqueteNutri -C .\backend-nutrivida @archivosNutri
   if ($LASTEXITCODE -ne 0) { throw 'No se pudo preparar la transferencia' }
   scp $paqueteNutri 'backend-nutrivida:/home/ubuntu/nutrivida-fases-2-4.tar'
   ```

3. En la terminal SSH, sustituir `RUTA_DEL_REPOSITORIO` por la ruta confirmada. Comparar los archivos antes de copiar. En `SecurityConfig.java`, `OpenApiConfig.java` y `UsuarioRepository.java` coinciden cambios de ambas fases. Integrar manualmente cualquier diferencia propia del servidor antes de sustituirlos.

   ```bash
   cd RUTA_DEL_REPOSITORIO
   test "$(git branch --show-current)" = prueba
   git status --short --branch
   git log -1 --oneline
   paquete="$HOME/nutrivida-fases-2-4.tar"
   temporal=$(mktemp -d)
   tar -tf "$paquete"
   tar -xf "$paquete" -C "$temporal"
   while IFS= read -r archivo; do
     if [ -f "$archivo" ]; then diff -u -- "$archivo" "$temporal/$archivo" || true; fi
   done < <(tar -tf "$paquete")
   ```

   Después de confirmar `prueba` y revisar los diffs, copiar y compilar sin tests.

   ```bash
   (
     set -e
     test "$(git branch --show-current)" = prueba
     while IFS= read -r archivo; do
       install -D -m 0644 -- "$temporal/$archivo" "$archivo"
     done < <(tar -tf "$paquete")
     git diff --check
     ./mvnw -Dmaven.test.skip=true package
   )
   ```

4. Arrancar el JAR generado con el procedimiento existente de EC2, la misma Wallet y los secretos del proceso. Mantener el túnel de Windows en 8081. Verificar `curl -fsS http://localhost:8081/api/v1/estado` desde Windows y abrir `http://localhost:8081/swagger-ui/index.html`. En `NutriVidaReact`, usar `npm ci`, `npm run build` y `npm run dev` con Node 24. Vite usa el túnel por defecto cuando `NUTRIVIDA_BACKEND` no selecciona otro destino.

## Verificación mínima y recorridos para tres videos

1. **Catálogo y administración.** En móvil, mostrar el listado de usuarios. Crear una categoría, editar un servicio para destacarlo y ponerlo en oferta, buscarlo en el catálogo público y abrir su detalle. Mostrar el umbral y la disponibilidad calculada.
2. **Reservas y agenda.** Entrar como paciente, reservar un bloque libre y recuperar el comprobante. Reprogramar y mostrar el historial. Entrar como nutricionista asignado a la cita, confirmar y registrar el resultado cuando corresponda. Desde Swagger, verificar HTTP 409 al ocupar dos veces el mismo bloque y HTTP 403 al intentar confirmar con otro profesional.
3. **Asignación y privacidad clínica.** Con una cita pendiente confirmar que el profesional todavía carece de acceso clínico. Crear la asignación con ADMIN. Como nutricionista registrar ficha, dos mediciones y un plan. Como paciente mostrar evolución y plan. Verificar HTTP 403 con otro profesional y con un administrador al consultar el expediente. Revocar y comprobar que el paciente conserva su historial.

## Inventario de cambios

- Backend nuevo. `CategoriaController`, `ClinicaController`, `ClinicaContratos`, modelos `AsignacionClinica`, `Categoria`, `CitaHistorial`, `Medicion` y `PlanAlimenticio`, sus cinco repositorios y `ClinicaService`.
- Backend editado. Configuración `OpenApiConfig` y `SecurityConfig`, controladores `CatalogoCitasErrores`, `CitaController`, `NutricionistaController` y `ServicioController`, contratos `CatalogoContratos` y `CitaContratos`, modelos `Cita` y `Servicio`, repositorios `CitaRepository`, `ServicioRepository` y `UsuarioRepository`, servicios `AgendaService`, `CatalogoService` y `CitaService`, y `README.md`.
- Frontend nuevo. `src/hooks/useConsultaApi.js`, organismos `pacientes_nutricionista.jsx` y `seguimiento_clinico.jsx`, páginas `asignaciones.jsx`, `comprobante_cita.jsx`, `detalle_servicio.jsx` y `seguimiento.jsx`.
- Frontend editado. `App.jsx`, `RutaProtegida.jsx`, moléculas `tarjeta_cita.jsx` y `tarjeta_servicio.jsx`, organismos `formulario_catalogo.jsx`, `formulario_cita.jsx`, `formulario_cita.test.jsx`, `lista_citas.jsx` y `navegacion.jsx`, `useCitas.js`, `index.css`, `utils/citas.js`, páginas `agendar_cita.jsx`, `catalogo.jsx`, `gestion_citas.jsx`, `panel_nutricionista.jsx`, `servicios.jsx` y `usuarios.jsx`, y `README.md`.
