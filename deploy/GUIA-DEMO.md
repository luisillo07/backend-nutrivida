# Demostración de NutriVida en 10 minutos

| Minuto | Qué mostrar |
| --- | --- |
| 0–1 | Abre la URL pública HTTPS y muestra la portada. Abre `/usuarios` sin sesión y verifica la redirección al login. |
| 1–2 | Inicia sesión con el administrador de prueba. Recarga `/usuarios` y muestra que se mantiene el acceso. |
| 2–4 | Crea un usuario de prueba con correo único. Encuéntralo en la lista y usa **Ver** para consultar su ID. Edita nombre y apellido, guarda y recarga para comprobar el cambio. |
| 4–5 | En otra sesión del navegador, inicia sesión con el usuario recién creado. Abre `/usuarios` directamente y muestra el mensaje de acceso denegado. |
| 5–6 | Desde el administrador, cancela una primera confirmación de desactivación. Confirma la segunda. La fila pasa a **Inactivo**. Recarga la otra sesión y muestra que vuelve al login. |
| 6–8 | Abre Swagger, ejecuta `POST /api/auth/login` y usa **Authorize**. Ejecuta `GET /api/usuarios` y muestra el registro inactivo. Mantén credenciales y JWT fuera de la proyección siempre que sea posible. |
| 8–9 | Explica el recorrido React → Axios → Spring Security → Controller → Service → Repository → JPA → Oracle. Indica que BCrypt verifica la contraseña y que Spring rechaza el JWT si su cuenta está inactiva o carece del rol requerido. |
| 9–10 | Cierra sesión y vuelve a abrir `/usuarios`. Explica que el cierre borra el JWT de la pestaña y que el backend también verifica su caducidad. |

En una sesión recién iniciada, la expiración es de 30 minutos. Prepara las dos ventanas y un correo de prueba disponible antes de presentar. El CRUD de usuarios usa la base configurada en Spring. Las citas conservan su funcionamiento local en React y se pierden al recargar.
