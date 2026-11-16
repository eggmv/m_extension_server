package eu.kanade.tachiyomi.network

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import java.util.concurrent.ConcurrentHashMap

/**
 * Domain mirrors pushed by the host app through /setHostMirrors: a source
 * whose site rotates domains can be pointed at a mirror of the user's
 * choice. The rewrite applies to every request any loaded extension makes,
 * regardless of the URL its code hardcodes.
 */
object HostMirrors {
    private val targets = ConcurrentHashMap<String, String>()

    fun set(mirrors: Map<String, String>) {
        targets.clear()
        for ((host, target) in mirrors) {
            val key = host.trim().lowercase()
            val value = target.trim()
            if (key.isNotEmpty() && value.isNotEmpty()) {
                targets[key] = value
            }
        }
    }

    fun mirrorTargetFor(url: HttpUrl): HttpUrl? {
        val host = url.host
        val target =
            targets[host]
                ?: targets[host.removePrefix("www.")]
                ?: targets["www.$host"]
                ?: return null
        val parsed = target.toHttpUrlOrNull() ?: return null
        return url
            .newBuilder()
            .scheme(parsed.scheme)
            .host(parsed.host)
            .port(parsed.port)
            .build()
    }

    val interceptor =
        Interceptor { chain ->
            val request = chain.request()
            val mirrored =
                mirrorTargetFor(request.url) ?: return@Interceptor chain.proceed(request)
            chain.proceed(request.newBuilder().url(mirrored).build())
        }
}
