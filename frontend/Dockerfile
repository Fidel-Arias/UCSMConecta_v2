# ==============================================================================
# Etapa de Ejecución del Frontend con Bun en Alpine Linux
# ==============================================================================
FROM oven/bun:1-alpine AS runner

WORKDIR /app

# Copiar manifiesto de dependencias y lockfile
COPY package.json bun.lock ./

# Instalar dependencias completas (incluye soporte de tailwind)
RUN bun install --frozen-lockfile

# Copiar el código fuente y assets
COPY . .

# Exponer el puerto del servidor frontend
EXPOSE 3000

ENV NODE_ENV=production
ENV PORT=3000

# Healthcheck interno para asegurar disponibilidad
HEALTHCHECK --interval=10s --timeout=5s --retries=5 \
  CMD wget -q --spider http://localhost:3000 || exit 1

# Iniciar servidor Bun unificado
CMD ["bun", "src/index.ts"]
