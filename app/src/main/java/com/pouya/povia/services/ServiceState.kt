package com.pouya.povia.services

import kotlinx.coroutines.flow.MutableStateFlow

/** Real running state of the services (not a saved preference). */
object ServiceState {
    val bubble = MutableStateFlow(false)
    val standby = MutableStateFlow(false)
}
