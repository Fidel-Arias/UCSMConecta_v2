#!/usr/bin/env bash
# Comprueba que las cabeceras de seguridad llegan (una sola vez) en distintos tipos de respuesta.
# Uso:  ./verificar-cabeceras.sh [URL_BASE]      (por defecto https://student.ucsmconecta.org.pe)
# Solo hace peticiones HEAD/GET a la URL indicada. Sale con error si falta o se repite alguna cabecera.
BASE="${1:-https://student.ucsmconecta.org.pe}"
BASE="${BASE%/}"
REQUERIDAS=(x-frame-options x-content-type-options referrer-policy permissions-policy content-security-policy)
[[ "$BASE" == https://* ]] && REQUERIDAS+=(strict-transport-security)
# raíz (HTML), ruta inexistente (HTML de la SPA), API por el proxy (JSON), login por el proxy, imagen estática
RUTAS=(/ /ruta-que-no-existe /api/v2/auth/csrf /login /ic_app.png)
fallos=0
for ruta in "${RUTAS[@]}"; do
  cab=$(curl -s -o /dev/null -D - --max-time 15 "$BASE$ruta" | tr -d '\r' | tr 'A-Z' 'a-z')
  estado=$(printf '%s\n' "$cab" | head -1 | cut -d' ' -f2)
  linea=""
  for h in "${REQUERIDAS[@]}"; do
    n=$(printf '%s\n' "$cab" | grep -c "^$h:")
    if [ "$n" -ne 1 ]; then linea+=" $h=$n"; fallos=$((fallos+1)); fi
  done
  if [ -z "$linea" ]; then printf 'OK     %-26s (HTTP %s) todas las cabeceras, una vez cada una\n' "$ruta" "$estado"
  else printf 'FALLA  %-26s (HTTP %s) cabeceras con cantidad distinta de 1:%s\n' "$ruta" "$estado" "$linea"; fi
done
[ "$fallos" -eq 0 ] && echo "RESULTADO: todo en orden" || { echo "RESULTADO: $fallos problema(s)"; exit 1; }
