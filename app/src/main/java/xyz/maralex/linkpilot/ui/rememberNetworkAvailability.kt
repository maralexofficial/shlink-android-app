package xyz.maralex.linkpilot.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

@Composable
internal fun rememberNetworkAvailability(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }
    fun isValidated(): Boolean = manager.activeNetwork?.let { network ->
        manager.getNetworkCapabilities(network)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    } ?: false
    var online by remember(manager) { mutableStateOf(isValidated()) }
    DisposableEffect(manager) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { online = isValidated() }
            override fun onLost(network: Network) { online = isValidated() }
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) { online = isValidated() }
        }
        manager.registerDefaultNetworkCallback(callback)
        online = isValidated()
        onDispose { manager.unregisterNetworkCallback(callback) }
    }
    return online
}
