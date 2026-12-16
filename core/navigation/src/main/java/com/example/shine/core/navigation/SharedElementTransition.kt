package com.example.shine.core.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.ui.LocalNavAnimatedContentScope

/**
 * Provides the root [SharedTransitionScope] from `SharedTransitionLayout` down to feature screens
 * without coupling screen signatures to animation scopes.
 */
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/**
 * Holds resolved transition scopes so parent containers can resolve [LocalSharedTransitionScope]
 * and `LocalNavAnimatedContentScope` once and propagate them into lazy items.
 */
class SharedTransitionScopes(
    val sharedScope: SharedTransitionScope,
    val animatedScope: AnimatedVisibilityScope,
)

@Composable
fun rememberSharedTransitionScopes(): SharedTransitionScopes? {
    val sharedScope = LocalSharedTransitionScope.current ?: return null
    val animatedScope = LocalNavAnimatedContentScope.current
    return remember(sharedScope, animatedScope) {
        SharedTransitionScopes(
            sharedScope = sharedScope,
            animatedScope = animatedScope,
        )
    }
}

/**
 * Applies a Navigation 3 shared element transition for [key] when both
 * [LocalSharedTransitionScope] and `LocalNavAnimatedContentScope` are present.
 * Returns `this` unchanged in standalone previews or tests outside `NavDisplay`.
 */
@Composable
fun Modifier.sharedElement(key: Any): Modifier {
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val animatedScope = LocalNavAnimatedContentScope.current
    return with(sharedScope) {
        this@sharedElement.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedScope,
        )
    }
}

/**
 * Applies a Navigation 3 shared bounds transition for [key] when both
 * [LocalSharedTransitionScope] and `LocalNavAnimatedContentScope` are present.
 * Returns `this` unchanged in standalone previews or tests outside `NavDisplay`.
 */
@Composable
fun Modifier.sharedBounds(key: Any): Modifier {
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val animatedScope = LocalNavAnimatedContentScope.current
    return with(sharedScope) {
        this@sharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedScope,
        )
    }
}
