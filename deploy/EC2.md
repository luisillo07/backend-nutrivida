# Instalación manual en EC2 Ubuntu

Nginx publica React, `/api/` y Swagger con el mismo origen y sirve `index.html` para rutas de React Router. La plantilla usa Java en `127.0.0.1:8081`, de modo que un backend anterior en 8080 puede seguir disponible durante la comprobación. Se requiere SSH con un usuario autorizado con `sudo`, Java 21 en EC2, un dominio con DNS apuntado a la instancia y un backend con acceso al esquema y wallet existentes de Oracle.

## 1. Compilar y enviar

Ejecuta desde el directorio que contiene los dos repositorios, con las ramas de integración aplicadas. Sustituye el alias SSH antes de ejecutar.

```bash
(cd backend-nutrivida && bash mvnw clean verify)
(cd NutriVidaReact && npm ci && npm run test:run && npm run build)

EC2_SSH='ubuntu@REEMPLAZA_HOST_EC2'
NUTRI_RELEASE="$(date -u +%Y%m%dT%H%M%SZ)"
NUTRI_ARCHIVO="/tmp/nutrivida-web-${NUTRI_RELEASE}.tar.gz"
tar -C NutriVidaReact/dist -czf "$NUTRI_ARCHIVO" .
ssh "$EC2_SSH" "mkdir -p nutrivida/incoming/$NUTRI_RELEASE"
scp "$NUTRI_ARCHIVO" \
    backend-nutrivida/target/backend-nutrivida-0.0.1-SNAPSHOT.jar \
    backend-nutrivida/deploy/nutrivida.nginx.conf \
    "$EC2_SSH:nutrivida/incoming/$NUTRI_RELEASE/"
printf 'Release enviado %s\n' "$NUTRI_RELEASE"
ssh "$EC2_SSH"
```

## 2. Arrancar y validar Spring en loopback

En la sesión de EC2, asigna el identificador del paso anterior. Comprueba que el puerto 8081 esté libre y revisa `java -version`. Si hay otro servicio escuchando en 8081, usa un puerto libre tanto en Java como en `proxy_pass`.

Prepara `~/nutrivida/backend.env` con permisos `600` usando la configuración privada ya operativa en la instancia. El archivo debe ser sintaxis de shell: asignaciones entre comillas para `DB_USERNAME`, `DB_PASSWORD` y `JWT_SECRET`. Si la conexión actual usa otro alias o ubicación de wallet, añade `SPRING_DATASOURCE_URL`. Conserva ese archivo fuera de Git y del directorio de Nginx.

```bash
NUTRI_RELEASE='REEMPLAZA_ID_RELEASE'
NUTRI_ENTRADA="$HOME/nutrivida/incoming/$NUTRI_RELEASE"
chmod 600 "$HOME/nutrivida/backend.env"
java -version
ss -ltn 'sport = :8081'
cd "$NUTRI_ENTRADA" || exit
umask 077
(
    set -a
    . "$HOME/nutrivida/backend.env" || exit
    set +a
    : "${DB_USERNAME:?Falta DB_USERNAME}" "${DB_PASSWORD:?Falta DB_PASSWORD}" "${JWT_SECRET:?Falta JWT_SECRET}"
    nohup java -jar backend-nutrivida-0.0.1-SNAPSHOT.jar \
        --server.address=127.0.0.1 --server.port=8081 \
        > backend.log 2>&1 < /dev/null &
    echo $! > backend.pid
)
tail -n 60 backend.log
curl --retry 10 --retry-connrefused --retry-delay 2 -fsS http://127.0.0.1:8081/api/estado
```

Si falla el arranque, revisa `backend.log` y corrige primero la conexión, el esquema o el puerto. El inicio anterior sigue disponible si usa el 8080. Para parar esta ejecución identifica el PID de `backend.pid` con `ps -fp "$(cat backend.pid)"` y, tras verificar que pertenece al JAR, usa `kill "$(cat backend.pid)"`. Este arranque manual debe repetirse tras reiniciar la instancia.

## 3. Publicar React, API y Swagger con HTTPS

Sustituye el dominio por el registro DNS real. Asegura que el grupo de seguridad permite TCP 80 y 443 para la web y limita TCP 22 al acceso administrativo autorizado. El backend queda en loopback. Si el dominio ya tiene un bloque en Nginx, incorpora las ubicaciones y el `root` a ese bloque para evitar dos configuraciones con el mismo `server_name`.

```bash
NUTRI_DOMINIO='REEMPLAZA_DOMINIO_PUBLICO'
sudo apt-get update
sudo apt-get install -y nginx certbot python3-certbot-nginx
sudo install -d "/var/www/nutrivida/releases/$NUTRI_RELEASE"
sudo tar -xzf "$NUTRI_ENTRADA/nutrivida-web-$NUTRI_RELEASE.tar.gz" \
    -C "/var/www/nutrivida/releases/$NUTRI_RELEASE"
sudo ln -sfn "/var/www/nutrivida/releases/$NUTRI_RELEASE" /var/www/nutrivida/current
sed "s/NUTRIVIDA_DOMINIO/$NUTRI_DOMINIO/" "$NUTRI_ENTRADA/nutrivida.nginx.conf" \
    | sudo tee /etc/nginx/sites-available/nutrivida.conf >/dev/null
sudo ln -sfn /etc/nginx/sites-available/nutrivida.conf /etc/nginx/sites-enabled/nutrivida.conf
sudo nginx -t && sudo systemctl reload nginx
sudo certbot --nginx --redirect -d "$NUTRI_DOMINIO"
```

La plantilla inicial usa HTTP para el arranque y la emisión del certificado. Usa HTTPS antes de introducir credenciales reales o mostrar datos. Para la demostración usa una cuenta administradora de prueba ya aprovisionada y cuentas de paciente de prueba.

## 4. Verificar desde fuera de la instancia

Desde otro equipo, donde DNS resuelva el dominio:

```bash
NUTRI_ORIGEN='https://REEMPLAZA_DOMINIO_PUBLICO'
curl -fsS "$NUTRI_ORIGEN/api/estado"
curl -fsS -o /dev/null "$NUTRI_ORIGEN/usuarios"
curl -fsSL -o /dev/null "$NUTRI_ORIGEN/swagger-ui.html"
curl -fsS -o /dev/null "$NUTRI_ORIGEN/v3/api-docs"
curl -sS -o /dev/null -w '%{http_code}\n' "$NUTRI_ORIGEN/api/usuarios"
```

La última petición debe devolver `401`. Abre `$NUTRI_ORIGEN/login` en Chromium y ejecuta el guion. Para verificar el entorno Oracle, crea un usuario de prueba, recarga y comprueba el detalle desde el frontend y desde Swagger. Si también dispones de acceso de lectura a Oracle, verifica la misma fila por su ID y observa `ACTIVO=N` después de desactivarla.

Para volver a una compilación anterior de React, apunta `/var/www/nutrivida/current` a su directorio en `releases`. Coordina el cambio con la versión del backend que corresponda y vuelve a comprobar `/api/estado` y el login.
