package com.planner.feature.calculator

import androidx.lifecycle.ViewModel
import com.planner.feature.calculator.engine.CalcKey
import com.planner.feature.calculator.engine.CalcState
import com.planner.feature.calculator.engine.CalculatorEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class CalculatorViewModel @Inject constructor() : ViewModel() {
    private val _state = MutableStateFlow(CalcState())
    val state: StateFlow<CalcState> = _state.asStateFlow()

    fun onKey(key: CalcKey) = _state.update { CalculatorEngine.reduce(it, key) }
}
