package com.rgbintegral.vibecli.ui.console

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rgbintegral.vibecli.cognitive.LlmClient
import com.rgbintegral.vibecli.cognitive.LlmException
import com.rgbintegral.vibecli.cognitive.LlmSettings
import com.rgbintegral.vibecli.cognitive.LlmSettingsStore
import com.rgbintegral.vibecli.cognitive.OutputSummarizer
import com.rgbintegral.vibecli.data.CommandPlan
import com.rgbintegral.vibecli.data.ToolRegistry
import com.rgbintegral.vibecli.exec.TermuxExecutor
import com.rgbintegral.vibecli.shizuku.ShizukuController
import com.rgbintegral.vibecli.shizuku.ShizukuState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/**
 * Consola: interpreta instrucciones en lenguaje natural con el modelo,
 * confirma el plan y lo ejecuta en Termux.
 */
class ConsoleViewModel(application: Application) : AndroidViewModel(application) {

    private val termuxExecutor: TermuxExecutor by lazy { TermuxExecutor(application) }
    private val shizukuController: ShizukuController by lazy { ShizukuController(application) }
    private val toolRegistry: ToolRegistry by lazy { ToolRegistry(application) }
    private val llmSettingsStore: LlmSettingsStore by lazy { LlmSettingsStore(application) }
    private val okHttpClient: OkHttpClient by lazy { OkHttpClient.Builder().build() }

    // El cliente se reconstruye cuando el usuario guarda nuevos ajustes del modelo.
    private var llmClient: LlmClient? = null

    private fun llmClient(): LlmClient {
        return llmClient ?: LlmClient(okHttpClient, llmSettingsStore.load()).also { llmClient = it }
    }

    val shizukuState: StateFlow<ShizukuState>
        get() = shizukuController.state

    private val _plan = MutableStateFlow<CommandPlan?>(null)
    val plan: StateFlow<CommandPlan?> = _plan.asStateFlow()

    private val _execution = MutableStateFlow<com.rgbintegral.vibecli.data.ExecutionResult?>(null)
    val execution: StateFlow<com.rgbintegral.vibecli.data.ExecutionResult?> = _execution.asStateFlow()

    private val _summary = MutableStateFlow<String?>(null)
    val summary: StateFlow<String?> = _summary.asStateFlow()

    private val _isPlanning = MutableStateFlow(false)
    val isPlanning: StateFlow<Boolean> = _isPlanning.asStateFlow()

    private val _isExecuting = MutableStateFlow(false)
    val isExecuting: StateFlow<Boolean> = _isExecuting.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _llmSettings = MutableStateFlow(llmSettingsStore.load())
    val llmSettings: StateFlow<LlmSettings> = _llmSettings.asStateFlow()

    init {
        shizukuController.start()
    }

    override fun onCleared() {
        shizukuController.stop()
        super.onCleared()
    }

    fun planCommand(instruccion: String) {
        val texto = instruccion.trim()
        if (texto.isBlank()) return
        viewModelScope.launch {
            _isPlanning.value = true
            _error.value = null
            try {
                val plan = llmClient().planCommand(
                    texto,
                    toolRegistry.tools.value,
                    shizukuController.state.value
                )
                _plan.value = plan
            } catch (e: LlmException) {
                _error.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo interpretar la instrucción. Revisa los ajustes del modelo."
            } catch (e: Exception) {
                _error.value = "No se pudo interpretar la instrucción. Revisa los ajustes del modelo."
            } finally {
                _isPlanning.value = false
            }
        }
    }

    fun confirmAndExecute() {
        val plan = _plan.value ?: return
        viewModelScope.launch {
            _isExecuting.value = true
            _error.value = null
            try {
                val result = termuxExecutor.execute(plan)
                _execution.value = result
                _summary.value = OutputSummarizer.summarize(result, plan)
                _plan.value = null
            } catch (e: Exception) {
                _error.value = "No se pudo ejecutar el comando en Termux."
            } finally {
                _isExecuting.value = false
            }
        }
    }

    fun cancelPlan() {
        _plan.value = null
    }

    fun clearResult() {
        _execution.value = null
        _summary.value = null
    }

    fun saveLlmSettings(settings: LlmSettings) {
        viewModelScope.launch {
            llmSettingsStore.save(settings)
            llmClient = LlmClient(okHttpClient, settings)
            _llmSettings.value = settings
        }
    }
}
