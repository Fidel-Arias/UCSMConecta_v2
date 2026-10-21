import { serve } from "bun";
import index from "./index.html";

const BACKEND_URL = process.env.BACKEND_URL || "http://localhost:8080";

async function proxyToBackend(req: Request): Promise<Response> {
  const url = new URL(req.url);
  const targetUrl = new URL(url.pathname + url.search, BACKEND_URL);

  const headers = new Headers(req.headers);
  // Evitar enviar cabecera Host con guiones bajos (viola RFC 1123 en Tomcat)
  if (!targetUrl.host.includes('_')) {
    headers.set("host", targetUrl.host);
  } else {
    headers.set("host", url.host);
  }

  // Alinear Origin y Referer con el backend para que el CsrfFilter de Spring Security no bloquee la petición por discordancia de origen
  if (headers.has("origin") && !targetUrl.origin.includes('_')) {
    headers.set("origin", targetUrl.origin);
  }
  if (headers.has("referer") && !targetUrl.origin.includes('_')) {
    try {
      const refUrl = new URL(headers.get("referer")!);
      headers.set("referer", new URL(refUrl.pathname + refUrl.search, targetUrl.origin).toString());
    } catch (_) {
      headers.set("referer", targetUrl.origin);
    }
  }

  headers.set("x-forwarded-host", url.host);
  headers.set("x-forwarded-proto", url.protocol.replace(":", ""));
  headers.set("x-forwarded-port", url.port || "3550");
  headers.set("x-forwarded-for", "127.0.0.1");

  const body = req.method !== "GET" && req.method !== "HEAD" ? await req.blob() : undefined;

  const res = await fetch(targetUrl.toString(), {
    method: req.method,
    headers,
    body,
    redirect: "manual",
  });

  const responseHeaders = new Headers();
  res.headers.forEach((value, key) => {
    if (key.toLowerCase() === "location") {
      try {
        const loc = new URL(value, BACKEND_URL);
        responseHeaders.set("location", loc.pathname + loc.search);
      } catch (_) {
        responseHeaders.set("location", value);
      }
    } else {
      responseHeaders.set(key, value);
    }
  });

  // Propagación de cookies del servidor al navegador
  if (typeof (res.headers as any).getSetCookie === "function") {
    const cookies: string[] = (res.headers as any).getSetCookie();
    if (cookies.length > 0) {
      responseHeaders.delete("set-cookie");
      for (const cookie of cookies) {
        responseHeaders.append("set-cookie", cookie);
      }
    }
  }

  return new Response(res.body, {
    status: res.status,
    statusText: res.statusText,
    headers: responseHeaders,
  });
}

const port = Number(process.env.PORT) || 3550;

const server = serve({
  port,
  routes: {
    "/api/*": async (req) => {
      return proxyToBackend(req);
    },
    "/login": async (req) => {
      return proxyToBackend(req);
    },
    "/logout": async (req) => {
      return proxyToBackend(req);
    },
    "/static/*": async (req) => {
      const url = new URL(req.url);
      const filePath = `${process.cwd()}${url.pathname}`;
      const file = Bun.file(filePath);
      if (await file.exists()) {
        return new Response(file);
      }
      return new Response("Not found", { status: 404 });
    },
    "/ic_app.png": async () => {
      const file = Bun.file(`${process.cwd()}/static/ic_app.png`);
      if (await file.exists()) {
        return new Response(file);
      }
      return new Response("Not found", { status: 404 });
    },
    // Serve index.html for all unmatched routes.
    "/*": index,
  },

  development: process.env.NODE_ENV !== "production" && {
    // Enable browser hot reloading in development
    hmr: true,

    // Echo console logs from the browser to the server
    console: true,
  },
});

console.log(`🚀 UCSMConecta_Web running at ${server.url} (Backend proxy -> ${BACKEND_URL})`);
