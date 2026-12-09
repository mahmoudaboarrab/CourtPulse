package com.courtpulse.app.ui.components

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil.compose.SubcomposeAsyncImage

/**
 * صورة من رابط (Coil) مع fallback مضمون:
 * - الرابط null أو فاضي → الـ fallback على طول.
 * - أثناء التحميل أو لو التحميل فشل (404 / مفيش نت / رابط بايظ) → الـ fallback، والخطأ بيتسجّل في Logcat (tag: RemoteImage).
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
    SubcomposeAsyncImage(
        model = url,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        loading = { fallback() },
        error = { fallback() },
        onError = { state -> Log.w("RemoteImage", "Failed to load $url", state.result.throwable) }
    )
}
