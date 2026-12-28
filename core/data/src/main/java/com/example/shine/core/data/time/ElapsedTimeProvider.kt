package com.example.shine.core.data.time

import android.os.SystemClock
import javax.inject.Inject
import javax.inject.Singleton

fun interface ElapsedTimeProvider {
    fun elapsedRealtime(): Long
}

@Singleton
class SystemElapsedTimeProvider @Inject constructor() : ElapsedTimeProvider {
    override fun elapsedRealtime(): Long = SystemClock.elapsedRealtime()
}
