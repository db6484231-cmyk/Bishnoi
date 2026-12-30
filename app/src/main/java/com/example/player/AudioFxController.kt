package com.example.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import com.example.data.model.AudioEffectsState
import com.example.data.model.EqualizerBandUi
import com.example.data.model.EqualizerPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class AudioFxController {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var attachedSessionId: Int = 0

    private val _state = MutableStateFlow(AudioEffectsState())
    val state: StateFlow<AudioEffectsState> = _state.asStateFlow()

    @Synchronized
    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == attachedSessionId) return
        releaseEffectsOnly()
        attachedSessionId = audioSessionId

        val eq = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
        val bass = runCatching { BassBoost(0, audioSessionId) }.getOrNull()

        equalizer = eq
        bassBoost = bass

        if (eq == null) {
            _state.update { it.copy(isHardwareSupported = false) }
            return
        }

        runCatching {
            val range = eq.bandLevelRange
            val minMb = range.getOrNull(0)?.toInt() ?: -1500
            val maxMb = range.getOrNull(1)?.toInt() ?: 1500
            val bandCount = eq.numberOfBands.toInt().coerceIn(1, 5)
            val currentLevels = _state.value.bands

            val hwBands = (0 until bandCount).map { idx ->
                val centerHz = (eq.getCenterFreq(idx.toShort()) / 1000).coerceAtLeast(30)
                val label = if (centerHz >= 1000) {
                    val khz = centerHz / 1000f
                    if (khz % 1f == 0f) "${khz.toInt()}kHz" else String.format("%.1fkHz", khz)
                } else {
                    "${centerHz}Hz"
                }
                val existingLevel = currentLevels.getOrNull(idx)?.levelMb?.coerceIn(minMb, maxMb) ?: 0
                EqualizerBandUi(
                    index = idx,
                    centerFreqHz = centerHz,
                    label = label,
                    levelMb = existingLevel,
                )
            }

            _state.update {
                it.copy(
                    isHardwareSupported = true,
                    minLevelMb = minMb,
                    maxLevelMb = maxMb,
                    bands = hwBands,
                )
            }
            applyCurrentStateToHardware()
        }.onFailure {
            _state.update { it.copy(isHardwareSupported = false) }
        }
    }

    @Synchronized
    fun setEnabled(enabled: Boolean) {
        _state.update { it.copy(isEnabled = enabled) }
        applyCurrentStateToHardware()
    }

    @Synchronized
    fun selectPreset(preset: EqualizerPreset) {
        _state.update { current ->
            val updatedBands = current.bands.mapIndexed { idx, band ->
                val target = preset.bandOffsetsMb.getOrElse(idx) { 0 }
                    .coerceIn(current.minLevelMb, current.maxLevelMb)
                band.copy(levelMb = target)
            }
            current.copy(
                isEnabled = true,
                selectedPreset = preset,
                bands = updatedBands,
                bassBoostStrength = preset.bassStrength.coerceIn(0, 1000),
            )
        }
        applyCurrentStateToHardware()
    }

    @Synchronized
    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        _state.update { current ->
            val clamped = levelMb.coerceIn(current.minLevelMb, current.maxLevelMb)
            val updatedBands = current.bands.map { band ->
                if (band.index == bandIndex) band.copy(levelMb = clamped) else band
            }
            current.copy(
                isEnabled = true,
                selectedPreset = EqualizerPreset.CUSTOM,
                bands = updatedBands,
            )
        }
        applyCurrentStateToHardware()
    }

    @Synchronized
    fun setBassBoostStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _state.update { current ->
            current.copy(
                isEnabled = true,
                selectedPreset = EqualizerPreset.CUSTOM,
                bassBoostStrength = clamped,
            )
        }
        applyCurrentStateToHardware()
    }

    private fun applyCurrentStateToHardware() {
        val current = _state.value
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = current.isEnabled
                if (current.isEnabled) {
                    current.bands.forEach { band ->
                        if (band.index < eq.numberOfBands) {
                            eq.setBandLevel(
                                band.index.toShort(),
                                band.levelMb.coerceIn(current.minLevelMb, current.maxLevelMb).toShort()
                            )
                        }
                    }
                }
            }
        }
        runCatching {
            bassBoost?.let { bass ->
                bass.enabled = current.isEnabled && current.bassBoostStrength > 0
                if (bass.strengthSupported) {
                    bass.setStrength(current.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        }
    }

    private fun releaseEffectsOnly() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
    }

    @Synchronized
    fun release() {
        releaseEffectsOnly()
        attachedSessionId = 0
    }
}
