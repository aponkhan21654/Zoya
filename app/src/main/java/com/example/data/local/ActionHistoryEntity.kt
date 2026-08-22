package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.ExecutedAction

@Entity(tableName = "action_history")
data class ActionHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val toolName: String,
    val summary: String,
    val rawParameters: String,
    val result: String,
    val isSuccess: Boolean,
    val sassyComment: String,
    val timestamp: Long
) {
    fun toDomain(): ExecutedAction = ExecutedAction(
        id = id,
        toolName = toolName,
        summary = summary,
        rawParameters = rawParameters,
        result = result,
        isSuccess = isSuccess,
        sassyComment = sassyComment,
        timestamp = timestamp
    )

    companion object {
        fun fromDomain(action: ExecutedAction): ActionHistoryEntity = ActionHistoryEntity(
            toolName = action.toolName,
            summary = action.summary,
            rawParameters = action.rawParameters,
            result = action.result,
            isSuccess = action.isSuccess,
            sassyComment = action.sassyComment,
            timestamp = action.timestamp
        )
    }
}
