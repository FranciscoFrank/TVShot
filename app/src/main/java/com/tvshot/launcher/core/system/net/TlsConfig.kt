package com.tvshot.launcher.core.system.net

import android.content.Context
import com.tvshot.launcher.R
import java.net.InetAddress
import java.net.Socket
import java.security.KeyStore
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManager
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * TLS для HTTPS на Android 6 (CLAUDE.md §7): `network_security_config` з'явився лише в API 24, а
 * системне сховище не містить ISRG Root X1/X2. Довіряємо системному сховищу **плюс** корені з `res/raw`.
 */
object TlsConfig {
    private val BUNDLED_ROOTS = intArrayOf(R.raw.isrg_root_x1, R.raw.isrg_root_x2)

    fun socketFactory(context: Context): SSLSocketFactory {
        val bundled = BUNDLED_ROOTS.flatMap { PemCertificates.parse(context.resources.openRawResource(it)) }
        return socketFactory(bundled)
    }

    fun socketFactory(extraRoots: List<X509Certificate>): SSLSocketFactory {
        val ctx = SSLContext.getInstance("TLS")
        ctx.init(null, arrayOf<TrustManager>(trustManager(extraRoots)), null)
        return Tls12SocketFactory(ctx.socketFactory)
    }

    fun trustManager(extraRoots: List<X509Certificate>): X509TrustManager {
        val managers = mutableListOf(x509(null))
        if (extraRoots.isNotEmpty()) {
            val store = KeyStore.getInstance(KeyStore.getDefaultType())
            store.load(null, null)
            extraRoots.forEachIndexed { i, cert -> store.setCertificateEntry("bundled-$i", cert) }
            managers += x509(store)
        }
        return CompositeTrustManager(managers)
    }

    private fun x509(store: KeyStore?): X509TrustManager {
        val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        factory.init(store)
        return factory.trustManagers.filterIsInstance<X509TrustManager>().first()
    }
}

/** Обгортка, що явно вмикає TLS 1.2 (на API 23 він підтримується, але не гарантовано типовий). */
internal class Tls12SocketFactory(private val delegate: SSLSocketFactory) : SSLSocketFactory() {
    override fun getDefaultCipherSuites(): Array<String> = delegate.defaultCipherSuites
    override fun getSupportedCipherSuites(): Array<String> = delegate.supportedCipherSuites
    override fun createSocket(s: Socket, host: String, port: Int, autoClose: Boolean) =
        patch(delegate.createSocket(s, host, port, autoClose))
    override fun createSocket(host: String, port: Int) = patch(delegate.createSocket(host, port))
    override fun createSocket(host: String, port: Int, localHost: InetAddress, localPort: Int) =
        patch(delegate.createSocket(host, port, localHost, localPort))
    override fun createSocket(host: InetAddress, port: Int) = patch(delegate.createSocket(host, port))
    override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress, localPort: Int) =
        patch(delegate.createSocket(address, port, localAddress, localPort))

    private fun patch(socket: Socket): Socket {
        if (socket is SSLSocket) {
            val supported = socket.supportedProtocols.toSet()
            val wanted = listOf("TLSv1.3", "TLSv1.2").filter { it in supported }
            if (wanted.isNotEmpty()) socket.enabledProtocols = wanted.toTypedArray()
        }
        return socket
    }
}
