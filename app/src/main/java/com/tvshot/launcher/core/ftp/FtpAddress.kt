package com.tvshot.launcher.core.ftp

import java.net.Inet4Address
import java.net.NetworkInterface

/** IPv4-адреса приставки для рядка `ftp://<ip>:2121`. */
object FtpAddress {
    /**
     * Вибір серед (ім'я інтерфейсу, список IPv4): Ethernet (`eth*`) раніше за Wi-Fi й решту;
     * `127.*` і link-local `169.254.*` пропускаються. `null`, якщо мережі немає.
     */
    fun pick(candidates: List<Pair<String, List<String>>>): String? =
        candidates
            .sortedBy { (name, _) -> if (name.startsWith("eth")) 0 else if (name.startsWith("wlan")) 1 else 2 }
            .firstNotNullOfOrNull { (_, ips) -> ips.firstOrNull { !it.startsWith("127.") && !it.startsWith("169.254.") } }

    /** Читає інтерфейси системи; швидко, але блокує: не з головного потоку. */
    fun current(): String? {
        val list = try {
            NetworkInterface.getNetworkInterfaces()?.toList().orEmpty().filter { it.isUp && !it.isLoopback }.map { ni ->
                ni.name to ni.inetAddresses.toList().filterIsInstance<Inet4Address>().mapNotNull { it.hostAddress }
            }
        } catch (_: Exception) {
            emptyList()
        }
        return pick(list)
    }

    fun url(ip: String, port: Int = FtpServer.DEFAULT_PORT) = "ftp://$ip:$port"
}
