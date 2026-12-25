package com.emm.data.seed

import com.emm.data.HelloDb
import com.emm.data.deck.insertDeck
import com.emm.data.flashcard.insertCardsWithExamples
import com.emm.data.localfirst.LocalFirstWrite
import com.emm.data.remote.DataStore
import com.emm.domain.deck.Deck
import com.emm.domain.deck.DeckRepository
import com.emm.domain.deck.DefaultDeckSelectionRepository
import com.emm.domain.flashcard.CreateFlashcardInput
import com.emm.domain.flashcard.CreateFlashcardWithExamplesInput
import com.emm.domain.flashcard.Example
import com.emm.domain.ids.DeckId
import com.emm.domain.ids.FlashcardId
import com.emm.domain.ids.toDeckId
import com.emm.domain.ids.toFlashcardId
import com.emm.domain.seed.SeedDataInitializer
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

// Order matters: the flag goes last, so a start that stops earlier is finished by the next one. The
// deck name arrives from the app layer so this module needs no Android resource lookup.
@LocalFirstWrite
class DefaultSeedDataInitializer(
    private val db: HelloDb,
    private val json: Json,
    private val ioDispatcher: CoroutineDispatcher,
    private val deckRepository: DeckRepository,
    private val dataStore: DataStore,
    private val deckSelectionRepository: DefaultDeckSelectionRepository,
    private val deckName: String,
) : SeedDataInitializer {

    override suspend fun ensureSeeded() {
        if (dataStore.hasSeededStarterDeck) return

        val existingDecks: List<Deck> = deckRepository.fetchAll().first()
        if (existingDecks.isEmpty()) {
            deckSelectionRepository.setDefaultDeckId(saveStarterDeck())
        } else {
            chooseOnlyDeckAsDefault(existingDecks)
        }
        dataStore.hasSeededStarterDeck = true
    }

    private suspend fun saveStarterDeck(): DeckId = withContext(ioDispatcher) {
        val deckId: DeckId = UUID.randomUUID().toString().toDeckId()
        val seededAt: Long = Instant.now().toEpochMilli()

        db.transaction {
            db.insertDeck(
                deckId = deckId.value,
                name = deckName,
                description = "",
                tags = emptyList(),
                now = seededAt,
            )
            db.insertCardsWithExamples(
                cards = STARTER_CARDS.map { card -> card.toCreateInput(deckId) },
                json = json,
                firstCreatedAt = seededAt,
                coroutineContext = coroutineContext,
            )
        }
        deckId
    }

    // The starter deck may have been saved by a start that stopped before choosing it, so a single deck
    // becomes the default.
    private fun chooseOnlyDeckAsDefault(existingDecks: List<Deck>) {
        val onlyDeck: Deck = existingDecks.singleOrNull() ?: return

        deckSelectionRepository.setDefaultDeckId(onlyDeck.id)
    }

    private companion object {
        // The app targets Spanish speakers learning English, so this content is not localized.
        val STARTER_CARDS: List<StarterCard> = listOf(
            StarterCard(
                "hello",
                "hola",
                "A friendly greeting used when you meet someone.",
                "/həˈloʊ/",
                "interjection",
                "She waved and said hello to everyone.",
                "Saludó con la mano y dijo hola a todos.",
            ),
            StarterCard(
                "water",
                "agua",
                "The clear liquid that fills rivers and falls as rain.",
                "/ˈwɔːtər/",
                "noun",
                "I drink a glass of water every morning.",
                "Bebo un vaso de agua cada mañana.",
            ),
            StarterCard(
                "friend",
                "amigo/a",
                "Someone you know well and like, outside your family.",
                "/frɛnd/",
                "noun",
                "My best friend lives next door.",
                "Mi mejor amigo vive al lado.",
            ),
            StarterCard(
                "to eat",
                "comer",
                "To put food in your mouth and swallow it.",
                "/iːt/",
                "verb",
                "We like to eat dinner together.",
                "Nos gusta comer juntos.",
            ),
            StarterCard(
                "house",
                "casa",
                "A building where people live.",
                "/haʊs/",
                "noun",
                "Their house has a red door.",
                "Su casa tiene una puerta roja.",
            ),
            StarterCard(
                "book",
                "libro",
                "A set of printed pages bound together to read.",
                "/bʊk/",
                "noun",
                "I finished the book last night.",
                "Terminé el libro anoche.",
            ),
            StarterCard(
                "to work",
                "trabajar",
                "To do a job, usually to earn money.",
                "/wɜːrk/",
                "verb",
                "He wants to work in another country.",
                "Él quiere trabajar en otro país.",
            ),
            StarterCard(
                "thank you",
                "gracias",
                "A phrase you say to show gratitude.",
                "/ˈθæŋk juː/",
                "phrase",
                "Thank you for coming to my party.",
                "Gracias por venir a mi fiesta.",
            ),
        )
    }
}

private data class StarterCard(
    val word: String,
    val translation: String,
    val meaning: String,
    val phonetic: String,
    val partOfSpeech: String,
    val example: String,
    val exampleTranslation: String,
) {

    fun toCreateInput(deckId: DeckId): CreateFlashcardWithExamplesInput {
        val flashcardId: FlashcardId = UUID.randomUUID().toString().toFlashcardId()
        return CreateFlashcardWithExamplesInput(
            flashcard = CreateFlashcardInput(
                id = flashcardId,
                deckId = deckId,
                word = word,
                meaning = meaning,
                translation = translation,
                phonetic = phonetic,
                partOfSpeech = partOfSpeech,
            ),
            examples = listOf(
                Example(
                    exampleId = flashcardId.value,
                    text = example,
                    translation = exampleTranslation,
                    type = "main",
                ),
            ),
        )
    }
}
