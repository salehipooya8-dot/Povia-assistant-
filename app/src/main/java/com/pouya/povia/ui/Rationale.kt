package com.pouya.povia.ui

/** Explanation dialog shown before asking for a permission. */
data class Rationale(
    val title: String,
    val text: String,
    val confirmLabel: String,
    val action: () -> Unit
)
