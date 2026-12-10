package com.courtpulse.app.ui.common

import com.courtpulse.app.core.CpException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Runs a simulated network fetch (300–800 ms, may fail via Dev Tools) and exposes
 * Loading → Ready / Failed, so screens can show skeleton / error states like the HTML.
 */
class Loader(private val scope: CoroutineScope, private val fetch: suspend () -> Unit) {
    private val _state = MutableStateFlow<Load<Unit>>(Load.Loading)
    val state: StateFlow<Load<Unit>> = _state.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        scope.launch {
            _state.value = Load.Loading
            _state.value = try {
                fetch()
                Load.Ready(Unit)
            } catch (_: CpException) {
                Load.Failed
            }
        }
    }
}

inline fun <T, R> Load<T>.map(f: (T) -> R): Load<R> = when (this) {
    Load.Loading -> Load.Loading
    Load.Failed -> Load.Failed
    is Load.Ready -> Load.Ready(f(value))
}

/** Combines a fetch state with observed data (null data after loading = failed / not found). */
fun <T : Any> Load<Unit>.withData(data: T?): Load<T> = when (this) {
    Load.Loading -> Load.Loading
    Load.Failed -> Load.Failed
    is Load.Ready -> if (data == null) Load.Failed else Load.Ready(data)
}
