package com.emm.hello.di.shared

import com.emm.domain.authoring.CaptureFlashcardUseCase
import com.emm.domain.authoring.EnrichCapturedFlashcardUseCase
import com.emm.domain.authoring.GeneratedLearningNoteMapper
import com.emm.domain.authoring.MarkEnrichmentFailedUseCase
import com.emm.domain.deck.ObserveCaptureDecksUseCase
import com.emm.domain.generation.GeneratedLearningNoteCardsPolicy
import com.emm.domain.generation.GeneratedLearningNoteCoreFieldsPolicy
import com.emm.domain.generation.GeneratedLearningNoteExamplePolicy
import com.emm.domain.generation.GeneratedLearningNoteQualityChecksPolicy
import com.emm.domain.generation.GeneratedLearningNoteTypeRequirementsPolicy
import com.emm.domain.generation.ValidateGeneratedLearningNoteUseCase
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val cardCreationModule: Module = module {
    factoryOf(::ObserveCaptureDecksUseCase)
    factoryOf(::CaptureFlashcardUseCase)
    factoryOf(::EnrichCapturedFlashcardUseCase)
    factoryOf(::MarkEnrichmentFailedUseCase)

    factoryOf(::ValidateGeneratedLearningNoteUseCase)
    factoryOf(::GeneratedLearningNoteCoreFieldsPolicy)
    factoryOf(::GeneratedLearningNoteTypeRequirementsPolicy)
    factoryOf(::GeneratedLearningNoteCardsPolicy)
    factoryOf(::GeneratedLearningNoteExamplePolicy)
    factoryOf(::GeneratedLearningNoteQualityChecksPolicy)
    factoryOf(::GeneratedLearningNoteMapper)
}
