import { serve } from "bun";
import index from "./index.html";

const BACKEND_URL = process.env.BACKEND_URL || "http://localhost:8080";

const proxyToBackend = async (req: Request) => {
  const url = new URL(req.url);
  const targetUrl = `${BACKEND_URL}${url.pathname}${url.search}`;

  const hasBody = req.method !== "GET" && req.method !== "HEAD";

  const res = await fetch(targetUrl, {
    headers: req.headers,
    method: req.method,
    body: hasBody ? req.body : undefined,
    redirect: "manual",
  });

  return res;
};

const port = Number(process.env.PORT) || 3000;

const server = serve({
  port,
  routes: {
    // Redirigir vista de login y procesamiento de formulario al Backend
    "/login": proxyToBackend,
    "/login/*": proxyToBackend,

    // Endpoints de API, OAuth2 y WebSockets
    "/api/*": proxyToBackend,
    "/oauth2/*": proxyToBackend,
    "/ws/*": proxyToBackend,

    // Recursos estáticos requeridos por el formulario /login de Spring Boot
    "/css/*": proxyToBackend,
    "/js/*": proxyToBackend,
    "/images/*": proxyToBackend,
    "/fonts/*": proxyToBackend,
    "/favicon.ico": () => new Response(Bun.file(`${process.cwd()}/src/ic_app.png`), {
      headers: { "Content-Type": "image/png" },
    }),

    // Rutas del Frontend React (SPA Fallback)
    "/*": index,
  },
});

console.log(`🚀 Servidor unificado corriendo en ${server.url}`);
