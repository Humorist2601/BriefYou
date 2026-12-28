package com.ay.briefyou.brief.net

import okhttp3.Interceptor
import okhttp3.Response

/** Marks the second try, so the app's own User-Agent isn't put back on it. */
object BrowserRetry

/**
 * Some sites refuse apps they don't know. Only when a request is refused that way (403 or 406) it is
 * made once more, identifying itself like a web browser. A request for a human check is left alone.
 */
object BrowserRetryInterceptor : Interceptor {
    private const val BROWSER_AGENT =
        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Mobile Safari/537.36"

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)
        if (request.method != "GET" || (response.code != 403 && response.code != 406)) return response
        if (response.header("cf-mitigated").equals("challenge", ignoreCase = true)) return response
        response.close()
        val retry =
            request.newBuilder()
                .header("User-Agent", BROWSER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8")
                .tag(BrowserRetry::class.java, BrowserRetry)
        if (request.header("Referer") == null) retry.header("Referer", "${request.url.scheme}://${request.url.host}/")
        return chain.proceed(retry.build())
    }
}
