package com.choom.app.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import com.choom.app.core.datastore.AppPreferences
import com.choom.app.core.di.IoDispatcher
import com.choom.app.playback.PlaybackPolicy
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class AudioOutputProfile(
    val id: String,
    val name: String,
    val bandLevelsMb: List<Int> = emptyList(),
    val presetIndex: Int? = null,
    val bassBoostStrength: Int = 0
)

data class AudioEffectsState(
    val audioSessionId: Int = 0,
    val isSessionAttached: Boolean = false,
    val bypassEnabled: Boolean = false,
    val autoApplyOnRouteChange: Boolean = true,
    val activeProfileId: String = "speaker",
    val activeRouteLabel: String = "Phone Speaker",
    val routeStatusNote: String = "Profiles persist per output route without interrupting playback.",
    val equalizerSupported: Boolean = false,
    val equalizerUnavailableReason: String? = "Start playback to initialize device equalizer session.",
    val bandCount: Int = 0,
    val bandCenterFreqHz: List<Int> = emptyList(),
    val bandLevelRangeMb: Pair<Int, Int> = -1500 to 1500,
    val bandLevelsMb: List<Int> = emptyList(),
    val presets: List<String> = emptyList(),
    val selectedPresetIndex: Int? = null,
    val bassBoostSupported: Boolean = false,
    val bassBoostUnavailableReason: String? = "Start playback to initialize bass enhancement.",
    val bassBoostStrength: Int = 0,
    val profiles: List<AudioOutputProfile> = AudioEffectsCodec.defaultProfiles()
)

object AudioEffectsCodec {
    fun defaultProfiles(): List<AudioOutputProfile> = listOf(
        AudioOutputProfile(id = "speaker", name = "Phone Speaker"),
        AudioOutputProfile(id = "headphones", name = "Wired Headphones"),
        AudioOutputProfile(id = "bluetooth", name = "Bluetooth / Car"),
        AudioOutputProfile(id = "usb", name = "USB DAC")
    )

    fun serializeProfiles(profiles: List<AudioOutputProfile>): String =
        profiles.joinToString(separator = "\n") { p ->
            val bands = p.bandLevelsMb.joinToString(",")
            val preset = p.presetIndex?.toString().orEmpty()
            "${p.id}|${p.name.replace("|", " ")}|$preset|${p.bassBoostStrength}|$bands"
        }

    fun deserializeProfiles(raw: String): List<AudioOutputProfile> {
        val defaults = defaultProfiles().associateBy { it.id }.toMutableMap()
        if (raw.isNotBlank()) {
            raw.lines().filter { it.isNotBlank() }.forEach { line ->
                val parts = line.split('|')
                if (parts.size >= 5) {
                    val id = parts[0].trim()
                    val name = parts[1].trim().ifEmpty { id }
                    val presetIndex = parts[2].trim().toIntOrNull()
                    val bass = parts[3].trim().toIntOrNull()?.coerceIn(0, 1000) ?: 0
                    val bands = parts[4].split(',')
                        .mapNotNull { it.trim().toIntOrNull() }
                    if (id.isNotEmpty()) {
                        defaults[id] = AudioOutputProfile(
                            id = id,
                            name = name,
                            bandLevelsMb = bands,
                            presetIndex = presetIndex,
                            bassBoostStrength = bass
                        )
                    }
                }
            }
        }
        return defaults.values.toList()
    }
}

@Singleton
class AudioEffectsManager @Inject constructor(
    private val appPreferences: AppPreferences,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    private val _state = MutableStateFlow(AudioEffectsState())
    val state: StateFlow<AudioEffectsState> = _state.asStateFlow()

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null

    init {
        scope.launch {
            val prefs = runCatching { appPreferences.state.first() }.getOrNull() ?: return@launch
            val loadedProfiles = AudioEffectsCodec.deserializeProfiles(prefs.audioEffectsSerializedProfiles)
            val activeId = prefs.audioEffectsActiveProfileId
                .takeIf { id -> loadedProfiles.any { it.id == id } }
                ?: loadedProfiles.first().id

            _state.update { current ->
                val activeProfile = loadedProfiles.first { it.id == activeId }
                current.copy(
                    bypassEnabled = prefs.audioEffectsBypass,
                    autoApplyOnRouteChange = prefs.audioEffectsAutoRoute,
                    activeProfileId = activeId,
                    profiles = loadedProfiles,
                    bandLevelsMb = resolveBandLevels(activeProfile, current.bandCount),
                    selectedPresetIndex = activeProfile.presetIndex,
                    bassBoostStrength = activeProfile.bassBoostStrength
                )
            }
            applyCurrentProfileToHardware()
        }
    }

    @Synchronized
    fun attachAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0) {
            return
        }
        if (_state.value.audioSessionId == audioSessionId && _state.value.isSessionAttached) {
            return
        }

        releaseHardwareEffects()

        var eqSupported = false
        var eqReason: String? = null
        var bands = 0
        val centerFreqs = mutableListOf<Int>()
        var range = -1500 to 1500
        val presetNames = mutableListOf<String>()

        runCatching {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            bands = eq.numberOfBands.toInt().coerceAtLeast(0)
            val rawRange = eq.bandLevelRange
            if (rawRange != null && rawRange.size >= 2) {
                range = rawRange[0].toInt() to rawRange[1].toInt()
            }
            for (i in 0 until bands) {
                centerFreqs += (eq.getCenterFreq(i.toShort()) / 1000).coerceAtLeast(1)
            }
            val numPresets = eq.numberOfPresets.toInt().coerceAtLeast(0)
            for (p in 0 until numPresets) {
                presetNames += eq.getPresetName(p.toShort()) ?: "Preset ${p + 1}"
            }
            eqSupported = bands > 0
            if (!eqSupported) {
                eqReason = "Device equalizer reported zero configurable frequency bands."
            }
        }.onFailure { err ->
            equalizer = null
            eqSupported = false
            eqReason = "Hardware equalizer unavailable on this audio session (${err.javaClass.simpleName})."
        }

        var bassSupported = false
        var bassReason: String? = null
        runCatching {
            val bb = BassBoost(0, audioSessionId)
            if (bb.strengthSupported) {
                bassBoost = bb
                bassSupported = true
            } else {
                bb.release()
                bassReason = "Bass boost strength adjustment is not supported by this output HAL."
            }
        }.onFailure { err ->
            bassBoost = null
            bassSupported = false
            bassReason = "Bass boost unavailable on this audio session (${err.javaClass.simpleName})."
        }

        _state.update { prev ->
            val activeProfile = prev.profiles.firstOrNull { it.id == prev.activeProfileId }
                ?: prev.profiles.first()
            prev.copy(
                audioSessionId = audioSessionId,
                isSessionAttached = true,
                equalizerSupported = eqSupported,
                equalizerUnavailableReason = eqReason,
                bandCount = bands,
                bandCenterFreqHz = centerFreqs,
                bandLevelRangeMb = range,
                bandLevelsMb = resolveBandLevels(activeProfile, bands),
                presets = presetNames,
                selectedPresetIndex = activeProfile.presetIndex?.takeIf { it in presetNames.indices },
                bassBoostSupported = bassSupported,
                bassBoostUnavailableReason = bassReason,
                bassBoostStrength = activeProfile.bassBoostStrength
            )
        }

        applyCurrentProfileToHardware()
    }

    @Synchronized
    fun detachAudioSession() {
        releaseHardwareEffects()
        _state.update {
            it.copy(
                audioSessionId = 0,
                isSessionAttached = false,
                equalizerSupported = false,
                equalizerUnavailableReason = "Start playback to initialize device equalizer session.",
                bassBoostSupported = false,
                bassBoostUnavailableReason = "Start playback to initialize bass enhancement."
            )
        }
    }

    fun setBypass(enabled: Boolean) {
        updateActiveStateAndPersist { state ->
            state.copy(
                bypassEnabled = enabled,
                routeStatusNote = if (enabled) {
                    "Master bypass active — audio signal is unprocessed."
                } else {
                    val activeName = state.profiles.firstOrNull { it.id == state.activeProfileId }?.name ?: "Profile"
                    "$activeName effects active."
                }
            )
        }
    }

    fun setAutoApplyOnRouteChange(enabled: Boolean) {
        updateActiveStateAndPersist { state ->
            state.copy(
                autoApplyOnRouteChange = enabled,
                routeStatusNote = if (enabled) {
                    "Auto-applies matching profile when output route changes."
                } else {
                    "Manual profile selection active."
                }
            )
        }
    }

    fun selectProfile(profileId: String) {
        updateActiveStateAndPersist { state ->
            val target = state.profiles.firstOrNull { it.id == profileId } ?: return@updateActiveStateAndPersist state
            state.copy(
                activeProfileId = target.id,
                bandLevelsMb = resolveBandLevels(target, state.bandCount),
                selectedPresetIndex = target.presetIndex,
                bassBoostStrength = target.bassBoostStrength,
                routeStatusNote = "Selected ${target.name} profile."
            )
        }
    }

    fun selectPreset(presetIndex: Int) {
        val eq = equalizer
        val presetLevels = if (eq != null) {
            runCatching {
                eq.usePreset(presetIndex.toShort())
                (0 until _state.value.bandCount).map { band ->
                    eq.getBandLevel(band.toShort()).toInt()
                }
            }.getOrNull()
        } else {
            null
        }

        updateActiveStateAndPersist { state ->
            if (presetIndex !in state.presets.indices) return@updateActiveStateAndPersist state
            val newBands = presetLevels ?: state.bandLevelsMb
            val updatedProfiles = state.profiles.map { profile ->
                if (profile.id == state.activeProfileId) {
                    profile.copy(bandLevelsMb = newBands, presetIndex = presetIndex)
                } else profile
            }
            state.copy(
                profiles = updatedProfiles,
                bandLevelsMb = newBands,
                selectedPresetIndex = presetIndex,
                routeStatusNote = "Preset: ${state.presets[presetIndex]}"
            )
        }
    }

    fun updateBandLevel(bandIndex: Int, levelMb: Int) {
        updateActiveStateAndPersist { state ->
            val (minMb, maxMb) = state.bandLevelRangeMb
            val clamped = levelMb.coerceIn(minMb, maxMb)
            val currentBands = if (state.bandLevelsMb.size > bandIndex) {
                state.bandLevelsMb.toMutableList()
            } else {
                MutableList(maxOf(state.bandCount, bandIndex + 1)) { 0 }
            }
            currentBands[bandIndex] = clamped

            val updatedProfiles = state.profiles.map { profile ->
                if (profile.id == state.activeProfileId) {
                    profile.copy(bandLevelsMb = currentBands, presetIndex = null)
                } else profile
            }
            state.copy(
                profiles = updatedProfiles,
                bandLevelsMb = currentBands,
                selectedPresetIndex = null
            )
        }
    }

    fun setBassBoostStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        updateActiveStateAndPersist { state ->
            val updatedProfiles = state.profiles.map { profile ->
                if (profile.id == state.activeProfileId) {
                    profile.copy(bassBoostStrength = clamped)
                } else profile
            }
            state.copy(
                profiles = updatedProfiles,
                bassBoostStrength = clamped
            )
        }
    }

    fun resetActiveProfile() {
        updateActiveStateAndPersist { state ->
            val flatBands = List(state.bandCount.coerceAtLeast(0)) { 0 }
            val updatedProfiles = state.profiles.map { profile ->
                if (profile.id == state.activeProfileId) {
                    profile.copy(
                        bandLevelsMb = flatBands,
                        presetIndex = null,
                        bassBoostStrength = 0
                    )
                } else profile
            }
            val activeName = updatedProfiles.firstOrNull { it.id == state.activeProfileId }?.name ?: "Profile"
            state.copy(
                profiles = updatedProfiles,
                bandLevelsMb = flatBands,
                selectedPresetIndex = null,
                bassBoostStrength = 0,
                routeStatusNote = "Reset $activeName to flat unprocessed curve."
            )
        }
    }

    fun onOutputRouteChanged(outputRouteLabel: String) {
        val mappedProfileId = PlaybackPolicy.resolveProfileRouteId(outputRouteLabel)
        updateActiveStateAndPersist { state ->
            if (!state.autoApplyOnRouteChange) {
                return@updateActiveStateAndPersist state.copy(activeRouteLabel = outputRouteLabel)
            }
            val target = state.profiles.firstOrNull { it.id == mappedProfileId }
                ?: return@updateActiveStateAndPersist state.copy(activeRouteLabel = outputRouteLabel)
            state.copy(
                activeRouteLabel = outputRouteLabel,
                activeProfileId = target.id,
                bandLevelsMb = resolveBandLevels(target, state.bandCount),
                selectedPresetIndex = target.presetIndex,
                bassBoostStrength = target.bassBoostStrength,
                routeStatusNote = "Auto-applied ${target.name} for $outputRouteLabel."
            )
        }
    }

    private fun updateActiveStateAndPersist(transform: (AudioEffectsState) -> AudioEffectsState) {
        var updatedSnapshot: AudioEffectsState? = null
        _state.update { prev ->
            transform(prev).also { updatedSnapshot = it }
        }
        applyCurrentProfileToHardware()
        val snap = updatedSnapshot ?: return
        scope.launch {
            appPreferences.setAudioEffectsConfig(
                bypass = snap.bypassEnabled,
                autoRoute = snap.autoApplyOnRouteChange,
                activeProfileId = snap.activeProfileId,
                serializedProfiles = AudioEffectsCodec.serializeProfiles(snap.profiles)
            )
        }
    }

    @Synchronized
    private fun applyCurrentProfileToHardware() {
        val snap = _state.value
        val active = !snap.bypassEnabled

        equalizer?.let { eq ->
            runCatching {
                eq.enabled = active
                if (active) {
                    val bands = eq.numberOfBands.toInt()
                    val (minMb, maxMb) = snap.bandLevelRangeMb
                    for (i in 0 until bands) {
                        val targetLevel = snap.bandLevelsMb.getOrElse(i) { 0 }.coerceIn(minMb, maxMb)
                        eq.setBandLevel(i.toShort(), targetLevel.toShort())
                    }
                }
            }
        }

        bassBoost?.let { bb ->
            runCatching {
                bb.enabled = active && snap.bassBoostStrength > 0
                if (active) {
                    bb.setStrength(snap.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        }
    }

    private fun releaseHardwareEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
    }

    private fun resolveBandLevels(profile: AudioOutputProfile, bandCount: Int): List<Int> {
        if (bandCount <= 0) return profile.bandLevelsMb
        return List(bandCount) { idx -> profile.bandLevelsMb.getOrElse(idx) { 0 } }
    }
}
