package com.noor.quran.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noor.quran.core.recitation.RecitationModelStorage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Where the on-device AI model is (iOS `RecitationModelRowModel.Phase`). */
public sealed interface RecitationModelPhase {
    public data object Checking : RecitationModelPhase

    public data object NotDownloaded : RecitationModelPhase

    public data class Downloading(val fraction: Double) : RecitationModelPhase {
        /** Whole percent shown in "Downloading… N%". */
        val percent: Int get() = (fraction.coerceIn(0.0, 1.0) * 100).roundToInt()
    }

    public data class Downloaded(val bytes: Long) : RecitationModelPhase

    public data object Failed : RecitationModelPhase
}

/**
 * State of the "AI recitation model" row, as the web's offline settings
 * (offline-settings.tsx) and iOS `RecitationModelRowModel`: Download when the
 * model is not on the device, its size and Delete when it is.
 */
public class RecitationModelRowModel(
    private val storage: RecitationModelStorage,
    /** [RecitationModelStorage.installedBytes] reads the disk, so it runs here. */
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _phase = MutableStateFlow<RecitationModelPhase>(RecitationModelPhase.Checking)
    public val phase: StateFlow<RecitationModelPhase> = _phase.asStateFlow()

    public fun refresh() {
        viewModelScope.launch { refreshNow() }
    }

    public fun download() {
        // Never start a second download over one in progress.
        if (_phase.value is RecitationModelPhase.Downloading) return
        _phase.value = RecitationModelPhase.Downloading(0.0)
        viewModelScope.launch {
            try {
                storage.download { fraction ->
                    _phase.update { if (it is RecitationModelPhase.Downloading) RecitationModelPhase.Downloading(fraction) else it }
                }
                _phase.value = RecitationModelPhase.Checking
                refreshNow()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _phase.value = RecitationModelPhase.Failed
            }
        }
    }

    public fun remove() {
        viewModelScope.launch {
            try {
                storage.remove()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _phase.value = RecitationModelPhase.Failed
                return@launch
            }
            refreshNow()
        }
    }

    private suspend fun refreshNow() {
        // Never interrupt a download in progress with a disk check.
        if (_phase.value is RecitationModelPhase.Downloading) return
        val bytes = try {
            withContext(ioDispatcher) { storage.installedBytes() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            0L
        }
        if (_phase.value is RecitationModelPhase.Downloading) return
        _phase.value = if (bytes > 0) RecitationModelPhase.Downloaded(bytes) else RecitationModelPhase.NotDownloaded
    }
}
