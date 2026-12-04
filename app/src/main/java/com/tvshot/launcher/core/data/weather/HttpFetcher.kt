package com.tvshot.launcher.core.data.weather

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocketFactory

/** Блокуючий GET; викликати лише з `Dispatchers.IO`. */
fun interface HttpFetcher {
    @Throws(IOException::class)
    fun get(url: String): String
}

class UrlConnectionFetcher(private val sslSocketFactory: SSLSocketFactory) : HttpFetcher {
    override fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            if (conn is HttpsURLConnection) conn.sslSocketFactory = sslSocketFactory
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.requestMethod = "GET"
            conn.setRequestProperty("Accept", "application/json")
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw IOException("HTTP $code")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000
    }
}
