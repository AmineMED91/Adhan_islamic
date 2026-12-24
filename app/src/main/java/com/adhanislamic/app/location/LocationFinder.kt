package com.adhanislamic.app.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.adhanislamic.core.Coordinates
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/** Position approximative, demandée une seule fois, sans les services Google. */
class LocationFinder(private val context: Context) {
    private val manager = context.getSystemService(LocationManager::class.java)

    /** À appeler seulement après l'accord de l'utilisateur. */
    suspend fun find(): Coordinates? {
        val provider = listOf("fused", LocationManager.NETWORK_PROVIDER)
            .firstOrNull { it in manager.allProviders && manager.isProviderEnabled(it) }
        val location = provider?.let { withTimeoutOrNull(TIMEOUT_MS) { current(it) } } ?: lastKnown()
        return location?.let { Coordinates(it.latitude, it.longitude) }
    }

    @SuppressLint("MissingPermission")
    private suspend fun current(provider: String): Location? = suspendCancellableCoroutine { continuation ->
        val cancel = CancellationSignal()
        continuation.invokeOnCancellation { cancel.cancel() }
        LocationManagerCompat.getCurrentLocation(
            manager, provider, cancel, ContextCompat.getMainExecutor(context),
        ) { if (continuation.isActive) continuation.resume(it) }
    }

    @SuppressLint("MissingPermission")
    private fun lastKnown(): Location? = manager.getProviders(true)
        .filter { it != LocationManager.GPS_PROVIDER }
        .mapNotNull { manager.getLastKnownLocation(it) }
        .maxByOrNull { it.time }

    private companion object {
        const val TIMEOUT_MS = 20_000L
    }
}
