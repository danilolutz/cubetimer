package com.danilolutz.cubetimer.feature.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import com.danilolutz.cubetimer.domain.solve.Solve

@Composable
internal fun ShareSolveImageEffect(requested: Boolean, layer: GraphicsLayer, solve: Solve,
    sharer: SolveImageSharer, onFinished: (String?) -> Unit) {
    LaunchedEffect(requested) {
        if (!requested) return@LaunchedEffect
        val bitmap = runCatching { layer.toImageBitmap().asAndroidBitmap() }.getOrNull()
        if (bitmap == null) {
            onFinished("Could not prepare the image to share.")
            return@LaunchedEffect
        }
        val error = runCatching { sharer.share(bitmap, solve.completedAtMillis) }
            .exceptionOrNull()?.let { "Could not share the solve." }
        onFinished(error)
    }
}
