// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.network

import android.content.Context
import coil3.ImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import okhttp3.OkHttpClient

/**
 * Image loader for user photos. Those images are not public: the server wants the access token, which
 * [client] adds (and refreshes on 401) only for the saved server's origin ([OriginBearerInterceptor]).
 * There is no disk cache, so no authorized image outlives the session on disk; the memory cache is
 * cleared when the session ends (AppContainer). Unsplash photos use the separate [stockImageLoader].
 */
fun userPhotoImageLoader(context: Context, client: OkHttpClient): ImageLoader =
    ImageLoader.Builder(context.applicationContext)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { client })) }
        .diskCache(null)
        .build()
