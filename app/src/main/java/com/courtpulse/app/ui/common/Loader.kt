package com.courtpulse.app.ui.common

/**
 * `Loader` (the simulated fetch) and `withData` are gone: screens now load straight from the backend with
 * [CpViewModel.load], which produces Loading → Ready(value) / Failed(code).
 */
inline fun <T, R> Load<T>.map(f: (T) -> R): Load<R> = when (this) {
    Load.Loading -> Load.Loading
    is Load.Failed -> this
    is Load.Ready -> Load.Ready(f(value))
}