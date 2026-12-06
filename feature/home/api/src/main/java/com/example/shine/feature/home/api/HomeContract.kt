package com.example.shine.feature.home.api

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.core.net.toUri
import com.example.shine.core.navigation.AppNavigator
import com.example.shine.core.navigation.AuthenticatedNavKey
import com.example.shine.core.navigation.deeplink.InternalDeepLinks
import com.example.shine.feature.home.HomeTab
import dagger.MapKey
import kotlinx.serialization.Serializable

@Serializable
data object HomeNavKey : AuthenticatedNavKey

object HomeDeepLinks {
    const val HOST_HOME = "home"
    const val HOME_URI = "${InternalDeepLinks.SCHEME_SHINE}://$HOST_HOME"
}

object HomeIntent {

    fun create(
        context: Context,
        flags: Int = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP,
    ): Intent = Intent(Intent.ACTION_VIEW, HomeDeepLinks.HOME_URI.toUri()).apply {
        setPackage(context.packageName)
        this.flags = flags
    }
}

@MapKey
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class HomeTabKey(val value: HomeTab)

fun interface HomeTabContentProvider {
    @Composable
    fun Content(navigator: AppNavigator)
}
