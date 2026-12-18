package com.example.exitalarm.alarm

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object AlarmEventBus {
    private val _ringing = MutableStateFlow(false)
    val ringing: StateFlow<Boolean> = _ringing

    fun setRinging(value: Boolean) {
        _ringing.value = value
    }
}
