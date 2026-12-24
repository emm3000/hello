package com.emm.hello.newfeatures.study

internal enum class StudyStage {
    Loading,
    Error,
    Empty,
    Recall,
    Grade,
    Done;

    val hasCard: Boolean
        get() = this == Recall || this == Grade
}

internal fun StudyUiState.stageOn(cardFace: CardFace): StudyStage = when {
    isLoading -> StudyStage.Loading
    loadError != null -> StudyStage.Error
    sessionFinished -> StudyStage.Done
    currentItem == null -> StudyStage.Empty
    cardFace == CardFace.Front -> StudyStage.Recall
    else -> StudyStage.Grade
}
