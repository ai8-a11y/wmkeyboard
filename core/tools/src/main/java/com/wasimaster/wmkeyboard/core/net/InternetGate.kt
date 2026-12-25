package com.wasimaster.wmkeyboard.core.net

import com.wasimaster.wmkeyboard.config.BuildConfig
import com.wasimaster.wmkeyboard.core.netlog.InternetPermission
import com.wasimaster.wmkeyboard.core.netlog.NoInternetPermissionException
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Refuses every request of an OkHttp client in a build without the internet
 * permission (#292), with the `IOException` its callers already handle as
 * "offline".
 *
 * An *application* interceptor, and it has to be: OkHttp looks the host up
 * before it runs the network interceptors, so by the time [NetLogInterceptor]
 * sees the request the lookup has already thrown the platform's
 * `SecurityException`, which nothing is ready to catch.
 *
 * The privacy variant ([BuildConfig.GEMINI_ONLY_NETWORK]) keeps the
 * permission but narrows the gate to one feature: only Gemini Transcribe,
 * whole clips and Live sessions alike, may pass. Every other request is
 * refused with the same exception the offline build answers with, before
 * any host lookup.
 */
object InternetGate : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        InternetPermission.check()
        val request = chain.request()
        if (BuildConfig.GEMINI_ONLY_NETWORK && !geminiTranscribe(request.url)) {
            throw NoInternetPermissionException()
        }
        return chain.proceed(request)
    }

    private fun geminiTranscribe(url: HttpUrl): Boolean =
        url.host.equals("generativelanguage.googleapis.com", ignoreCase = true) &&
            (url.encodedPath.startsWith("/v1beta/interactions") ||
                url.encodedPath.startsWith("/ws/google.ai.generativelanguage"))
}
