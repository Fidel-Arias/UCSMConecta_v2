package com.ucsm.conecta.ucsmconecta.shared.util

import jakarta.servlet.http.HttpServletRequest
import java.net.InetAddress

/** IP del cliente tal como la ve el servidor, y de dónde se obtuvo. */
data class ClientIp(
    /** Dirección IP literal (IPv4 o IPv6) o null si no hay ninguna válida. */
    val address: String?,
    /** x-forwarded-for, x-real-ip o remote-addr. Con remote-addr y una IP privada, el proxy no está enviando la IP real. */
    val source: String,
    val userAgent: String?,
    /** Cabecera X-Forwarded-For tal como llegó (recortada): para investigar si alguien intentó falsificarla. */
    val forwardedFor: String? = null
) {
    /** La IP es una dirección pública (no privada ni de loopback). */
    val isPublic: Boolean get() = address != null && !ClientIpResolver.isPrivate(address)
}

/**
 * Obtiene la IP pública de quien hizo la petición, detrás de Nginx.
 *
 * Orden de confianza:
 *  1. X-Real-IP: Nginx la SOBRESCRIBE con la IP que vio ($remote_addr), el cliente no puede ponerla.
 *  2. X-Forwarded-For de derecha a izquierda, tomando la primera dirección pública: Nginx agrega al final la IP que vio de
 *     verdad ($proxy_add_x_forwarded_for), y lo que queda a la izquierda lo pudo escribir el cliente (por eso nunca se
 *     toma el primer valor). Las privadas (red de Docker, el propio servidor) son nuestros proxies y se saltan.
 *  3. La dirección remota de la conexión.
 *
 * Solo es fiable si Nginx define esas dos cabeceras con proxy_set_header (ver backend/nginx/README-ip-cliente.md) y al
 * backend solo se llega por Nginx: si el puerto del backend o el 8080 del balanceador están abiertos, quien llegue directo
 * puede escribirlas. GET /api/v2/audit-logs/my-ip permite comprobarlo sin tocar nada.
 *
 * Las cabeceras se leen ANTES del ForwardedHeaderFilter de Spring (ClientIpCaptureFilter): ese filtro las oculta y cambia
 * request.remoteAddr por el PRIMER valor de X-Forwarded-For, que controla el cliente.
 */
object ClientIpResolver {

    const val ATTR_FORWARDED_FOR = "ucsm.clientip.forwarded-for"
    const val ATTR_REAL_IP = "ucsm.clientip.real-ip"
    const val ATTR_PEER = "ucsm.clientip.peer"

    fun resolve(request: HttpServletRequest): ClientIp = resolve(
        forwardedFor = request.getAttribute(ATTR_FORWARDED_FOR) as String? ?: request.getHeader("X-Forwarded-For"),
        realIp = request.getAttribute(ATTR_REAL_IP) as String? ?: request.getHeader("X-Real-IP"),
        remoteAddr = request.getAttribute(ATTR_PEER) as String? ?: request.remoteAddr,
        userAgent = request.getHeader("User-Agent")
    )

    fun resolve(forwardedFor: String?, realIp: String?, remoteAddr: String?, userAgent: String? = null): ClientIp {
        val ua = userAgent?.take(500)?.takeIf { it.isNotBlank() }
        val raw = forwardedFor?.take(200)?.takeIf { it.isNotBlank() }

        realIp?.trim()?.takeIf { isLiteral(it) && !isPrivate(it) }
            ?.let { return ClientIp(normalize(it), "x-real-ip", ua, raw) }

        forwardedFor?.split(',')?.map { it.trim() }?.asReversed()
            ?.firstOrNull { isLiteral(it) && !isPrivate(it) }
            ?.let { return ClientIp(normalize(it), "x-forwarded-for", ua, raw) }

        val remote = remoteAddr?.trim()?.takeIf { isLiteral(it) }
        return ClientIp(remote?.let(::normalize), "remote-addr", ua, raw)
    }

    /** Solo direcciones IP escritas como números: nunca se resuelve un nombre (sin consultas DNS). */
    fun isLiteral(value: String): Boolean {
        if (value.isEmpty() || value.length > 45) return false
        if (value.contains(':')) {
            return value.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' || it == ':' || it == '.' } && runCatching { InetAddress.getByName(value) }.isSuccess
        }
        val parts = value.split('.')
        return parts.size == 4 && parts.all { p -> p.isNotEmpty() && p.length <= 3 && p.all(Char::isDigit) && p.toInt() <= 255 }
    }

    fun isPrivate(value: String): Boolean {
        if (!isLiteral(value)) return false
        val a = InetAddress.getByName(value)
        val b = a.address
        val ula = b.size == 16 && (b[0].toInt() and 0xFE) == 0xFC // fc00::/7 (IPv6 privada)
        return a.isAnyLocalAddress || a.isLoopbackAddress || a.isLinkLocalAddress || a.isSiteLocalAddress || a.isMulticastAddress || ula
    }

    /** Forma canónica; una IPv4 mapeada en IPv6 (::ffff:1.2.3.4) se guarda como IPv4. */
    private fun normalize(value: String): String = InetAddress.getByName(value).hostAddress.substringBefore('%')
}
