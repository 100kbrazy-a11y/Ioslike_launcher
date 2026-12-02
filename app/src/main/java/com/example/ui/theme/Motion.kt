package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * How the launcher moves, in one place.
 *
 *  - Things that arrive or leave use EASE-OUT: they start fast, so the response is felt at once, then settle.
 *  - Things that are already on screen and just move use EASE-IN-OUT: they leave and arrive softly instead of snapping.
 *  - Things that physically move (an icon, a card, a panel following a finger) use SPRINGS, so velocity carries over.
 *  - Repeated actions (typing in search, switching pages by swipe, tapping an icon) get no decoration at all.
 */
object Motion {
    /** ease-out-quint: a fast start and a long, gentle landing. For enter and exit. */
    val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

    /** ease-in-out-quart: for elements that stay on screen and change place or size. */
    val EaseInOut = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)

    const val FAST = 140
    const val NORMAL = 240
    const val SLOW = 380

    fun <T> enter(ms: Int = NORMAL): FiniteAnimationSpec<T> = tween(ms, easing = EaseOut)

    /** Leaving is quicker than arriving: the thing is already gone in the person's mind. */
    fun <T> exit(ms: Int = FAST): FiniteAnimationSpec<T> = tween(ms, easing = EaseOut)

    fun <T> move(ms: Int = SLOW): FiniteAnimationSpec<T> = tween(ms, easing = EaseInOut)

    // Material 3 Expressive spring tokens (damping ratio, stiffness)
    /** default spatial: a small, friendly overshoot for things that move or resize */
    fun <T> spatial(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.8f, stiffness = 380f)

    /** fast spatial: press feedback and small controls */
    fun <T> spatialFast(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.6f, stiffness = 800f)

    /** slow spatial: full-screen and large surfaces */
    fun <T> spatialSlow(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.8f, stiffness = 200f)

    /** effects: colour and opacity never overshoot */
    fun <T> effects(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 1600f)
}
