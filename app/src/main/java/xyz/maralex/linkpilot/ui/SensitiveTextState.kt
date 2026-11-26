package xyz.maralex.linkpilot.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class SensitiveTextState {
    var value by mutableStateOf("")
        private set

    fun update(value: String) { this.value = value }
    fun clear() { value = "" }
}
