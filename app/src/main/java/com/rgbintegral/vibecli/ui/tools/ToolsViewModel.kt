package com.rgbintegral.vibecli.ui.tools

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rgbintegral.vibecli.data.ToolDefinition
import com.rgbintegral.vibecli.data.ToolRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Herramientas CLI: edita el catálogo de herramientas como JSON, valida y
 * aplica los cambios, restaura los valores base o elimina herramientas.
 */
class ToolsViewModel(application: Application) : AndroidViewModel(application) {

    private val toolRegistry: ToolRegistry by lazy { ToolRegistry(application) }

    val tools: StateFlow<List<ToolDefinition>>
        get() = toolRegistry.tools

    private val _jsonText = MutableStateFlow("")
    val jsonText: StateFlow<String> = _jsonText.asStateFlow()

    private val _validationErrors = MutableStateFlow<List<String>>(emptyList())
    val validationErrors: StateFlow<List<String>> = _validationErrors.asStateFlow()

    private val _lastApplied = MutableStateFlow(false)
    val lastApplied: StateFlow<Boolean> = _lastApplied.asStateFlow()

    // El registro carga su catálogo inicial de forma asíncrona; el editor se
    // refresca solo cuando el usuario no está editando el texto.
    private var jsonDirty = false

    init {
        load()
        viewModelScope.launch {
            toolRegistry.tools.collect {
                if (!jsonDirty) {
                    _jsonText.value = toolRegistry.exportJson()
                }
            }
        }
    }

    fun load() {
        _jsonText.value = toolRegistry.exportJson()
    }

    fun updateJson(text: String) {
        _jsonText.value = text
        _lastApplied.value = false
        jsonDirty = true
    }

    /**
     * Valida y aplica el JSON del editor. Como `ToolRegistry.importJson` es
     * suspend, el resultado real llega por [validationErrors] y [lastApplied];
     * el valor devuelto solo indica que la validación se inició (o que el
     * editor estaba vacío y no se inició nada).
     */
    fun applyJson(): Boolean {
        val text = _jsonText.value
        if (text.isBlank()) {
            _validationErrors.value = listOf("El editor JSON está vacío.")
            _lastApplied.value = false
            return false
        }
        viewModelScope.launch {
            val errors = toolRegistry.importJson(text)
            _validationErrors.value = errors
            _lastApplied.value = errors.isEmpty()
            if (errors.isEmpty()) {
                jsonDirty = false
                load()
            }
        }
        return true
    }

    fun restoreDefaults() {
        viewModelScope.launch {
            toolRegistry.restoreDefaults()
            jsonDirty = false
            load()
        }
    }

    fun deleteTool(id: String) {
        viewModelScope.launch {
            toolRegistry.delete(id)
            jsonDirty = false
            load()
        }
    }

    fun refreshJson() {
        load()
    }
}
