# IP pública del cliente en la auditoría

Cuando un administrador elimina una asistencia, la auditoría guarda su **IP pública**. El backend la toma de las cabeceras
que envía Nginx, así que **Nginx debe definirlas**. Sin eso, la auditoría guardaría la IP interna del servidor.

## 1. Qué debe tener cada bloque de Nginx que llega al backend o al panel

En el bloque `server` (o en cada `location` con `proxy_pass`) de `api.ucsmconecta.org.pe` y de `ucsmconecta.org.pe` (panel):

```nginx
proxy_set_header X-Real-IP       $remote_addr;
proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
proxy_set_header X-Forwarded-Proto $scheme;
proxy_set_header Host $host;
```

- `X-Real-IP $remote_addr` **sobrescribe** lo que mande el cliente: es la cabecera de la que más se fía el backend.
- `X-Forwarded-For $proxy_add_x_forwarded_for` **agrega** al final la IP que Nginx vio. Lo que está a la izquierda lo pudo
  escribir el cliente; el backend solo usa la última dirección pública.
- Si un `location` define sus propios `proxy_set_header`, Nginx **ignora** los del `server` en ese `location`: repítelos ahí.

Después: `sudo nginx -t && sudo systemctl reload nginx`.

## 2. Cómo comprobarlo, sin borrar nada

Con una sesión de administrador, abre en el navegador (o con curl y tu token):

    GET https://api.ucsmconecta.org.pe/api/v2/audit-logs/my-ip

Debe responder tu **IP pública** (puedes compararla con la que muestra `https://ifconfig.me`) con `"isPublic": true`.

| `source` que devuelve | Significado |
|---|---|
| `x-real-ip` | Correcto: Nginx está enviando la IP real. |
| `x-forwarded-for` | Funciona, pero falta `X-Real-IP` en ese bloque. Añádela. |
| `remote-addr` con `isPublic: false` | Nginx no envía la IP. Falta la configuración de arriba. |

Prueba de falsificación (debe **seguir devolviendo tu IP real**, no la inventada):

    curl -H "Authorization: Bearer <token>" -H "X-Forwarded-For: 8.8.8.8" -H "X-Real-IP: 8.8.8.8" \
         https://api.ucsmconecta.org.pe/api/v2/audit-logs/my-ip

Si devuelve `8.8.8.8`, Nginx **no** está sobrescribiendo `X-Real-IP`: la auditoría se podría falsificar.

## 3. Cuidados

- **Que solo se llegue por Nginx.** Si el puerto del backend (7550) o el 8080 del balanceador están abiertos a internet,
  quien llegue directo puede escribir esas cabeceras. El 7550 solo escucha en 127.0.0.1; falta cerrar el 8080.
- **El portal de participantes** (`student.`) hoy reemplaza `X-Forwarded-For` por `127.0.0.1` en su proxy, así que las
  acciones hechas desde el portal no tendrían IP real. No afecta a la eliminación de asistencias, que se hace desde el panel.
- Se guarda también la cabecera `X-Forwarded-For` cruda en el registro (`new_values.forwardedFor`) por si hay que
  investigar un intento de falsificación.
