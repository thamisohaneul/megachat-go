package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Collections

class NetworkMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var backOnlineBannerJob: Job? = null
    private val activeNetworks = Collections.synchronizedSet(mutableSetOf<Network>())
    private var callback: ConnectivityManager.NetworkCallback? = null

    private val _isOnline = MutableStateFlow(checkCurrentlyOnline())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _justCameBackOnline = MutableStateFlow(false)
    val justCameBackOnline: StateFlow<Boolean> = _justCameBackOnline.asStateFlow()

    init {
        registerCallback()
    }

    fun checkCurrentlyOnline(): Boolean {
        return runCatching {
            val cm = connectivityManager ?: return true
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    private fun registerCallback() {
        val cm = connectivityManager ?: return
        val netCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                activeNetworks.add(network)
                updateOnlineState(true)
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                val hasInternet =
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                if (hasInternet) {
                    activeNetworks.add(network)
                } else {
                    activeNetworks.remove(network)
                }
                val stillConnected = activeNetworks.isNotEmpty() || checkCurrentlyOnline()
                updateOnlineState(stillConnected)
            }

            override fun onLost(network: Network) {
                activeNetworks.remove(network)
                val stillConnected = activeNetworks.isNotEmpty() && checkCurrentlyOnline()
                updateOnlineState(stillConnected)
            }

            override fun onUnavailable() {
                activeNetworks.clear()
                updateOnlineState(false)
            }
        }
        callback = netCallback

        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, netCallback)
        }.onFailure {
            runCatching {
                cm.registerDefaultNetworkCallback(netCallback)
            }
        }
    }

    private fun updateOnlineState(nowOnline: Boolean) {
        scope.launch {
            val wasOnline = _isOnline.value
            if (wasOnline != nowOnline) {
                _isOnline.value = nowOnline
                if (!wasOnline && nowOnline) {
                    backOnlineBannerJob?.cancel()
                    _justCameBackOnline.value = true
                    backOnlineBannerJob = scope.launch {
                        delay(2000L)
                        _justCameBackOnline.value = false
                    }
                } else if (!nowOnline) {
                    backOnlineBannerJob?.cancel()
                    _justCameBackOnline.value = false
                }
            }
        }
    }

    fun unregister() {
        runCatching {
            callback?.let { connectivityManager?.unregisterNetworkCallback(it) }
        }
        callback = null
        backOnlineBannerJob?.cancel()
        scope.cancel()
    }
}
