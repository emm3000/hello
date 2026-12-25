package com.emm.data.curated

import com.emm.domain.generation.LearningDomain
import com.emm.domain.generation.LevelBand
import com.emm.domain.generation.PartOfSpeechTag
import com.emm.domain.generation.RegisterPreference

internal data class WordSpec(
    val expression: String,
    val partOfSpeech: PartOfSpeechTag,
    val levelBand: LevelBand,
    val domain: LearningDomain,
    val ipa: String,
    val definitionEn: String,
    val meaningEs: String,
    val whyUseful: String,
    val example: String,
    val translation: String,
    val commonMistake: String,
    val confusableWith: List<String>,
    val falseFriend: String = "",
    val sourceContext: String = "",
    val register: RegisterPreference = RegisterPreference.Neutral,
    val collocations: List<String> = emptyList(),
    val acceptedAnswers: List<String> = emptyList(),
    val productionHint: String = "",
)

internal data class CollocationSpec(
    val expression: String,
    val levelBand: LevelBand,
    val domain: LearningDomain,
    val ipa: String,
    val definitionEn: String,
    val meaningEs: String,
    val whyUseful: String,
    val example: String,
    val translation: String,
    val commonMistake: String,
    val confusableWith: List<String>,
    val collocations: List<String>,
    val usagePattern: String,
    val sourceContext: String,
    val clozeAnswer: String,
    val register: RegisterPreference = RegisterPreference.Neutral,
    val acceptedAnswers: List<String> = emptyList(),
    val productionHint: String = "",
)

internal data class SentencePatternSpec(
    val expression: String,
    val levelBand: LevelBand,
    val domain: LearningDomain,
    val definitionEn: String,
    val meaningEs: String,
    val whyUseful: String,
    val example: String,
    val translation: String,
    val commonMistake: String,
    val confusableWith: List<String>,
    val collocations: List<String>,
    val usagePattern: String,
    val clozeSentence: String,
    val clozeAnswer: String,
    val sourceContext: String,
    val register: RegisterPreference = RegisterPreference.Neutral,
    val acceptedAnswers: List<String> = emptyList(),
)
