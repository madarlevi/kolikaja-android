// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.network

import android.content.Context
import coil3.ImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import okhttp3.OkHttpClient
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val STOCK_IMAGE_HOST = "images.unsplash.com"
private const val CONNECT_SECONDS = 10L
private const val READ_SECONDS = 20L

/**
 * Image loader for internet photos. It has its own OkHttp client without the API's interceptors,
 * so no Authorization header or other KoliKaja credential can reach Unsplash. A network
 * interceptor (it also sees redirects) refuses every host except the Unsplash image CDN.
 */
fun stockImageLoader(context: Context, userAgent: String): ImageLoader {
    val client = OkHttpClient.Builder()
        .connectTimeout(CONNECT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(READ_SECONDS, TimeUnit.SECONDS)
        .addNetworkInterceptor { chain ->
            val request = chain.request()
            if (!request.isHttps || request.url.host != STOCK_IMAGE_HOST) throw IOException("Blocked image host")
            chain.proceed(request.newBuilder().header("User-Agent", userAgent).build())
        }
        .build()
    return ImageLoader.Builder(context.applicationContext)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { client })) }
        .build()
}
