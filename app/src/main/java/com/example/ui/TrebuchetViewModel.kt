package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.TrebuchetPreferences
import com.example.domain.calculator.TrebuchetCalculator
import com.example.domain.model.BuildStep
import com.example.domain.model.CutListItem
import com.example.domain.model.ScalePreset
import com.example.domain.model.SimulationResult
import com.example.domain.model.TrebuchetParam
import com.example.domain.model.TrebuchetRatioProfile
import com.example.domain.model.TrebuchetSpec
import com.example.domain.model.UnitSystem
import com.example.domain.physics.TrebuchetPhysics
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    BLUEPRINT("Blueprint"),
    CALCULATOR("Calculator"),
    BUILD_GUIDE("Build Guide")
}

data class TrebuchetUiState(
    val unitSystem: UnitSystem = UnitSystem.IMPERIAL,
    val spec: TrebuchetSpec = TrebuchetCalculator.createFromPreset(ScalePreset.TABLETOP),
    val simulation: SimulationResult = TrebuchetPhysics.simulate(
        TrebuchetCalculator.createFromPreset(ScalePreset.TABLETOP)
    ),
    val cutList: List<CutListItem> = emptyList(),
    val buildSteps: List<BuildStep> = emptyList(),
    val selectedTab: AppTab = AppTab.BLUEPRINT,
    val lastDriverParam: TrebuchetParam? = null,
    val isPlaying: Boolean = false,
    val playbackFrameIndex: Int = 0,
    val checkedBuildSteps: Set<Int> = emptySet(),
    val checkedCutParts: Set<String> = emptySet()
)

class TrebuchetViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = TrebuchetPreferences(application.applicationContext)

    private val initialSpec = TrebuchetCalculator.createFromPreset(ScalePreset.TABLETOP)
    private val _uiState = MutableStateFlow(
        buildDerivedState(
            spec = initialSpec,
            units = UnitSystem.IMPERIAL,
            tab = AppTab.BLUEPRINT,
            driver = null
        )
    )
    val uiState: StateFlow<TrebuchetUiState> = _uiState.asStateFlow()

    private var playbackJob: Job? = null
    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = prefs.savedState.first()
            if (saved != null) {
                _uiState.update { current ->
                    buildDerivedState(
                        spec = saved.spec,
                        units = saved.unitSystem,
                        tab = current.selectedTab,
                        driver = null,
                        checkedSteps = current.checkedBuildSteps,
                        checkedCuts = current.checkedCutParts
                    )
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun toggleUnitSystem() {
        val next = if (_uiState.value.unitSystem == UnitSystem.METRIC) {
            UnitSystem.IMPERIAL
        } else {
            UnitSystem.METRIC
        }
        applyChange(
            spec = _uiState.value.spec,
            units = next,
            driver = _uiState.value.lastDriverParam
        )
    }

    fun setUnitSystem(units: UnitSystem) {
        applyChange(
            spec = _uiState.value.spec,
            units = units,
            driver = _uiState.value.lastDriverParam
        )
    }

    fun setSyncProportions(enabled: Boolean) {
        val current = _uiState.value
        val updatedSpec = if (enabled) {
            // Re-harmonize to profile from current shortArmM when turning sync back on
            TrebuchetCalculator.buildScaledSpec(
                shortArmM = current.spec.shortArmM,
                profile = current.spec.profile,
                releasePinAngleDeg = current.spec.releasePinAngleDeg,
                syncProportions = true
            )
        } else {
            current.spec.copy(syncProportions = false)
        }
        applyChange(updatedSpec, current.unitSystem, null)
    }

    fun applyScalePreset(preset: ScalePreset) {
        val current = _uiState.value
        val updatedSpec = TrebuchetCalculator.createFromPreset(
            preset = preset,
            profile = current.spec.profile,
            syncProportions = true
        )
        applyChange(updatedSpec, current.unitSystem, TrebuchetParam.TOTAL_ARM)
    }

    fun selectProfile(profile: TrebuchetRatioProfile) {
        val current = _uiState.value
        val updatedSpec = TrebuchetCalculator.switchProfile(current.spec, profile)
        applyChange(updatedSpec, current.unitSystem, null)
    }

    fun updateParamFromDisplay(param: TrebuchetParam, displayValue: Double) {
        val current = _uiState.value
        val siValue = TrebuchetCalculator.displayValueToSi(param, displayValue, current.unitSystem)
        val updatedSpec = TrebuchetCalculator.updateParameter(current.spec, param, siValue)
        applyChange(updatedSpec, current.unitSystem, param)
    }

    fun updateParamFromSi(param: TrebuchetParam, siValue: Double) {
        val current = _uiState.value
        val updatedSpec = TrebuchetCalculator.updateParameter(current.spec, param, siValue)
        applyChange(updatedSpec, current.unitSystem, param)
    }

    fun optimizePinAngle() {
        val current = _uiState.value
        val optimal = current.simulation.optimalPinAngleDeg
        val updatedSpec = current.spec.copy(releasePinAngleDeg = optimal)
        applyChange(updatedSpec, current.unitSystem, TrebuchetParam.RELEASE_PIN_ANGLE)
    }

    fun togglePlaySimulation() {
        val state = _uiState.value
        if (state.simulation.frames.isEmpty()) return

        if (state.isPlaying) {
            playbackJob?.cancel()
            _uiState.update { it.copy(isPlaying = false) }
            return
        }

        val startIndex = if (state.playbackFrameIndex >= state.simulation.frames.lastIndex) {
            0
        } else {
            state.playbackFrameIndex
        }

        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            _uiState.update { it.copy(isPlaying = true, playbackFrameIndex = startIndex) }
            val totalFrames = _uiState.value.simulation.frames.size
            for (idx in startIndex until totalFrames) {
                _uiState.update { it.copy(playbackFrameIndex = idx) }
                delay(20L)
            }
            _uiState.update { it.copy(isPlaying = false) }
        }
    }

    fun resetSimulationPlayback() {
        playbackJob?.cancel()
        _uiState.update { it.copy(isPlaying = false, playbackFrameIndex = 0) }
    }

    fun scrubToFrame(index: Int) {
        playbackJob?.cancel()
        val maxIdx = (_uiState.value.simulation.frames.size - 1).coerceAtLeast(0)
        _uiState.update {
            it.copy(
                isPlaying = false,
                playbackFrameIndex = index.coerceIn(0, maxIdx)
            )
        }
    }

    fun toggleStepChecked(stepNumber: Int) {
        _uiState.update { state ->
            val next = if (stepNumber in state.checkedBuildSteps) {
                state.checkedBuildSteps - stepNumber
            } else {
                state.checkedBuildSteps + stepNumber
            }
            state.copy(checkedBuildSteps = next)
        }
    }

    fun toggleCutPartChecked(partName: String) {
        _uiState.update { state ->
            val next = if (partName in state.checkedCutParts) {
                state.checkedCutParts - partName
            } else {
                state.checkedCutParts + partName
            }
            state.copy(checkedCutParts = next)
        }
    }

    private fun applyChange(
        spec: TrebuchetSpec,
        units: UnitSystem,
        driver: TrebuchetParam?
    ) {
        playbackJob?.cancel()
        _uiState.update { current ->
            buildDerivedState(
                spec = spec,
                units = units,
                tab = current.selectedTab,
                driver = driver,
                checkedSteps = current.checkedBuildSteps,
                checkedCuts = current.checkedCutParts
            )
        }
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(250L)
            prefs.save(units, spec)
        }
    }

    private fun buildDerivedState(
        spec: TrebuchetSpec,
        units: UnitSystem,
        tab: AppTab,
        driver: TrebuchetParam?,
        checkedSteps: Set<Int> = emptySet(),
        checkedCuts: Set<String> = emptySet()
    ): TrebuchetUiState {
        val sim = TrebuchetPhysics.simulate(spec, unitSystem = units)
        val cuts = TrebuchetCalculator.generateCutList(spec, units)
        val steps = TrebuchetCalculator.generateBuildSteps(spec, units)
        return TrebuchetUiState(
            unitSystem = units,
            spec = spec,
            simulation = sim,
            cutList = cuts,
            buildSteps = steps,
            selectedTab = tab,
            lastDriverParam = driver,
            isPlaying = false,
            playbackFrameIndex = 0,
            checkedBuildSteps = checkedSteps,
            checkedCutParts = checkedCuts
        )
    }
}
