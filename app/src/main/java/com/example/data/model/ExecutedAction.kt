package com.example.data.model

data class ExecutedAction(
    val id: Long = System.currentTimeMillis(),
    val toolName: String,
    val summary: String,
    val rawParameters: String,
    val result: String,
    val isSuccess: Boolean = true,
    val sassyComment: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
