package com.emm.domain.authoring

import com.emm.domain.flashcard.toDefinitionEn
import com.emm.domain.flashcard.toExpression
import com.emm.domain.flashcard.toIntendedMeaningEs
import com.emm.domain.generation.EvaluationMode
import com.emm.domain.generation.GeneratedLearningNote
import com.emm.domain.generation.GeneratedNoteQualityCheck
import com.emm.domain.generation.GeneratedNoteQualityCode
import com.emm.domain.generation.GeneratedStudyCard
import com.emm.domain.generation.LearningDomain
import com.emm.domain.generation.LearningNoteType
import com.emm.domain.generation.LevelBand
import com.emm.domain.generation.PartOfSpeechTag
import com.emm.domain.generation.RegisterPreference
import com.emm.domain.generation.StudyCardType

fun sampleWordNote(): GeneratedLearningNote {
    return GeneratedLearningNote(
        noteId = "note-1",
        noteType = LearningNoteType.Word,
        expression = "borrow".toExpression(),
        intendedMeaningEs = "pedir prestado".toIntendedMeaningEs(),
        simpleDefinitionEn = "to take something and return it later".toDefinitionEn(),
        partOfSpeech = PartOfSpeechTag.Verb,
        register = RegisterPreference.Neutral,
        levelBand = LevelBand.A1_A2,
        domain = LearningDomain.DailyLife,
        whyUseful = "Sirve para hablar de prestamos.",
        exampleSentence = "Can I borrow your pen?",
        exampleTranslation = "Puedo pedirte prestado tu lapicero?",
        cards = listOf(recognitionCard(), productionCard()),
        qualityChecks = GeneratedNoteQualityCode.entries.map(::passedCheck),
    )
}

private fun recognitionCard(): GeneratedStudyCard = GeneratedStudyCard(
    cardId = "card-1",
    cardType = StudyCardType.Recognition,
    prompt = "borrow",
    expectedAnswer = "pedir prestado",
    evaluationMode = EvaluationMode.FlexibleText,
)

private fun productionCard(): GeneratedStudyCard = GeneratedStudyCard(
    cardId = "card-2",
    cardType = StudyCardType.Production,
    prompt = "Como dices pedir prestado en ingles?",
    expectedAnswer = "borrow",
    evaluationMode = EvaluationMode.Exact,
)

private fun passedCheck(code: GeneratedNoteQualityCode): GeneratedNoteQualityCheck =
    GeneratedNoteQualityCheck(code = code, passed = true, message = "ok")
