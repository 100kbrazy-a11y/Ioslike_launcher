package com.example

import android.app.Activity
import android.content.Intent
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import android.os.Message
import android.os.Parcelable
import android.os.SystemClock
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned

/**
 * Where the home screen's app icons are right now (window coordinates), so a swipe out of an app can be answered with the
 * position of that app's icon. Only the home grid and the dock report here.
 */
object GestureNavRegistry {
    private val rects = HashMap<String, HashMap<Any, RectF>>()
    private var lastLaunchPackage: String = ""
    private var lastLaunchAt = 0L
    private var contractAt = 0L

    fun update(pkg: String, token: Any, r: androidx.compose.ui.geometry.Rect) {
        rects.getOrPut(pkg) { HashMap() }[token] = RectF(r.left, r.top, r.right, r.bottom)
    }

    fun remove(pkg: String, token: Any) {
        rects[pkg]?.let {
            it.remove(token)
            if (it.isEmpty()) rects.remove(pkg)
        }
    }

    /** The icon of [pkg] that is actually on screen, if any (an icon on another page sits outside the window). */
    fun find(pkg: String, screenW: Int, screenH: Int): RectF? =
        rects[pkg]?.values?.firstOrNull { r ->
            val cx = (r.left + r.right) / 2f
            val cy = (r.top + r.bottom) / 2f
            r.width() > 1f && cx in 0f..screenW.toFloat() && cy in 0f..screenH.toFloat()
        }

    fun noteLaunch(pkg: String) {
        lastLaunchPackage = pkg
        lastLaunchAt = SystemClock.uptimeMillis()
    }

    /** true when the app that was just opened has an icon on the home screen, so its page is worth keeping. */
    fun launchedFromIconRecently(): Boolean =
        SystemClock.uptimeMillis() - lastLaunchAt < 3000L && rects[lastLaunchPackage]?.isNotEmpty() == true

    fun noteContract() {
        contractAt = SystemClock.uptimeMillis()
    }

    fun contractHandledRecently(): Boolean = SystemClock.uptimeMillis() - contractAt < 1500L
}

/** Marks an icon as the landing spot for [pkg] when its app closes with a swipe. */
fun Modifier.gestureNavTarget(pkg: String): Modifier = composed {
    val token = remember { Any() }
    DisposableEffect(pkg) { onDispose { GestureNavRegistry.remove(pkg, token) } }
    onGloballyPositioned { coords -> GestureNavRegistry.update(pkg, token, coords.boundsInWindow()) }
}

/**
 * Android's gesture-navigation contract for home screens. When the person swipes out of an app, the system starts the home
 * activity with a bundle naming the app and a callback; the launcher answers with the on-screen rectangle of that app's icon
 * and the system flies the app window into it, the same way the Pixel Launcher does.
 */
object GestureNavContract {
    private const val EXTRA_GESTURE_CONTRACT = "gesture_nav_contract_v1"
    private const val EXTRA_ICON_POSITION = "gesture_nav_contract_icon_position"
    private const val EXTRA_REMOTE_CALLBACK = "android.intent.extra.REMOTE_CALLBACK"
    private const val EXTRA_COMPONENT_NAME = "android.intent.extra.COMPONENT_NAME"

    @Suppress("DEPRECATION")
    private inline fun <reified T : Parcelable> Bundle.parcel(key: String): T? =
        if (Build.VERSION.SDK_INT >= 33) getParcelable(key, T::class.java) else getParcelable(key) as? T

    fun handle(activity: Activity, intent: Intent?) {
        val extras = intent?.getBundleExtra(EXTRA_GESTURE_CONTRACT) ?: return
        // answered once: a later resume of the same intent must not reply again
        intent.removeExtra(EXTRA_GESTURE_CONTRACT)
        val callback = extras.parcel<Message>(EXTRA_REMOTE_CALLBACK) ?: return
        val pkg = extras.parcel<android.content.ComponentName>(EXTRA_COMPONENT_NAME)?.packageName.orEmpty()
        GestureNavRegistry.noteContract()

        val view = activity.window.decorView
        val density = activity.resources.displayMetrics.density

        fun reply(rect: RectF) {
            runCatching {
                val msg = Message.obtain()
                msg.copyFrom(callback)
                msg.data = Bundle().apply { putParcelable(EXTRA_ICON_POSITION, rect) }
                callback.replyTo?.send(msg)
            }
        }

        fun fallback(): RectF {
            // no icon on screen: land on the middle of the dock, where an icon of this size would sit
            val size = 60f * density
            val cx = view.width / 2f
            val bottom = view.height - 40f * density
            return RectF(cx - size / 2f, bottom - size, cx + size / 2f, bottom)
        }

        val first = GestureNavRegistry.find(pkg, view.width, view.height)
        if (first != null) {
            reply(first)
        } else {
            // the home screen may still be laying out (cold start): give it a moment, then answer anyway
            view.postDelayed({
                reply(GestureNavRegistry.find(pkg, view.width, view.height) ?: fallback())
            }, 90L)
        }
    }
}
