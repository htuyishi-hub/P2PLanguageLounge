package tech.isano.language.lounge

import tech.isano.language.core.engine.rooms.LearningRoom

data class LoungeUiState(
    val rooms: List<LearningRoom> = emptyList(),
    val activeRoom: LearningRoom? = null,
    val participants: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val isCreating: Boolean = false,
    val isJoining: Boolean = false,
    val error: String? = null
)
