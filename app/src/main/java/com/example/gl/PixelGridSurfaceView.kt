package com.example.gl

import android.opengl.GLSurfaceView
import android.os.Build
import android.view.Surface
import android.view.SurfaceHolder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

@Composable
fun PixelGridSurfaceView(
  controller: PixelGridController,
  ecoMode: Boolean,
  targetFrameRateHz: Float = 0f,
  obscured: Boolean = false,
  reduceAnimations: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current.density
  val lifecycleOwner = LocalLifecycleOwner.current
  val renderer = remember(controller, density) { PixelGridRenderer(controller, density) }

  // Held in state so effects from later recompositions still see the view.
  val surfaceView = remember { mutableStateOf<GLSurfaceView?>(null) }

  // The GL layer is only a backdrop, so frames are requested on demand instead of on every vsync:
  // full rate while touch/sync effects run, ~30 fps for ambient motion, much less when covered or
  // in eco mode, and not at all with reduced animations (state changes still request a frame).
  LaunchedEffect(lifecycleOwner, ecoMode, obscured, reduceAnimations) {
    if (reduceAnimations) {
      surfaceView.value?.requestRender()
      return@LaunchedEffect
    }
    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
      while (true) {
        surfaceView.value?.requestRender()
        delay(
          when {
            ecoMode -> ECO_FRAME_MS
            obscured -> OBSCURED_FRAME_MS
            controller.isInteracting() -> ACTIVE_FRAME_MS
            else -> AMBIENT_FRAME_MS
          }
        )
      }
    }
  }

  LaunchedEffect(targetFrameRateHz) {
    surfaceView.value?.let { applySurfaceFrameRateHint(it, targetFrameRateHz) }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> {
          surfaceView.value?.onResume()
          surfaceView.value?.requestRender()
        }
        Lifecycle.Event.ON_PAUSE -> surfaceView.value?.onPause()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      controller.attachRenderCallback(null)
      lifecycleOwner.lifecycle.removeObserver(observer)
      surfaceView.value?.onPause()
    }
  }

  AndroidView(
    factory = { context ->
      GLSurfaceView(context).apply {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        holder.addCallback(
          object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
              applySurfaceFrameRateHint(this@apply, targetFrameRateHz)
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
              applySurfaceFrameRateHint(this@apply, targetFrameRateHz)
            }

            override fun surfaceDestroyed(holder: SurfaceHolder) = Unit
          }
        )
        setRenderer(renderer)
        renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
        surfaceView.value = this
        controller.attachRenderCallback { requestRender() }
        requestRender()
      }
    },
    modifier = modifier,
    update = { view ->
      surfaceView.value = view
      controller.attachRenderCallback { view.requestRender() }
    },
  )
}

private const val ACTIVE_FRAME_MS = 8L
private const val AMBIENT_FRAME_MS = 33L
private const val OBSCURED_FRAME_MS = 100L
private const val ECO_FRAME_MS = 180L

private fun applySurfaceFrameRateHint(view: GLSurfaceView, targetFrameRateHz: Float) {
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
    val surface = view.holder.surface
    if (surface != null && surface.isValid) {
      val compatibility =
        if (targetFrameRateHz > 0f) Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE
        else Surface.FRAME_RATE_COMPATIBILITY_DEFAULT
      runCatching { surface.setFrameRate(targetFrameRateHz.coerceAtLeast(0f), compatibility) }
    }
  }
}
