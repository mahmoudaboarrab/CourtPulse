package com.courtpulse.app.ui.components

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest

/**
 * Wikimedia (وسيرفرات صور تانية) بترفض بـ 403 الـ User-Agent الافتراضي بتاع OkHttp اللي Coil بيستعمله،
 * فبنبعت User-Agent واضح للتطبيق (اتأكدنا إنه بيرجّع HTTP 200).
 */
private const val IMAGE_USER_AGENT = "CourtPulse/1.0 (Android; dev testing)"

/**
 * صورة من رابط (Coil) مع fallback مضمون:
 * - الرابط null أو فاضي → الـ fallback على طول.
 * - أثناء التحميل أو لو التحميل فشل (404 / 403 / مفيش نت / رابط بايظ) → الـ fallback، والخطأ بيتسجّل في Logcat (tag: RemoteImage).
 * مشتركة بين Player و Owner.
 */
@Composable
fun RemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallback: @Composable () -> Unit
) {
    if (url.isNullOrBlank()) {
        Box(modifier = modifier) { fallback() }
        return
    }
    val context = LocalContext.current
    val request = remember(url) {
        ImageRequest.Builder(context)
            .data(url)
            .addHeader("User-Agent", IMAGE_USER_AGENT)
            .crossfade(true)
            .build()
    }
    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        loading = { fallback() },
        error = { fallback() },
        onError = { state -> Log.w("RemoteImage", "Failed to load $url", state.result.throwable) }
    )
}
