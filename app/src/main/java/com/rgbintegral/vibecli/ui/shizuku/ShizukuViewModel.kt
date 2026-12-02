package com.rgbintegral.vibecli.ui.shizuku

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.rgbintegral.vibecli.shizuku.ShizukuController
import com.rgbintegral.vibecli.shizuku.ShizukuState
import kotlinx.coroutines.flow.StateFlow

/**
 * Diagnóstico Shizuku: estado del servicio, solicitud de permiso y reintento
 * de conexión.
 */
class ShizukuViewModel(application: Application) : AndroidViewModel(application) {

    private val shizukuController: ShizukuController by lazy { ShizukuController(application) }

    val state: StateFlow<ShizukuState>
        get() = shizukuController.state

    init {
        shizukuController.start()
    }

    override fun onCleared() {
        shizukuController.stop()
        super.onCleared()
    }

    fun requestPermission() {
        shizukuController.requestPermission()
    }

    fun retry() {
        shizukuController.refresh()
    }

    fun refresh() {
        shizukuController.refresh()
    }
}
