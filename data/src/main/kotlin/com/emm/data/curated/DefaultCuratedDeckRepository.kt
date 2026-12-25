package com.emm.data.curated

import com.emm.data.HelloDb
import com.emm.data.deck.insertDeck
import com.emm.data.flashcard.insertCardsWithExamples
import com.emm.data.localfirst.LocalFirstWrite
import com.emm.domain.curated.CuratedDeck
import com.emm.domain.curated.CuratedDeckRepository
import com.emm.domain.flashcard.CreateFlashcardWithExamplesInput
import java.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

@LocalFirstWrite
class DefaultCuratedDeckRepository(
    private val db: HelloDb,
    private val json: Json,
    private val ioDispatcher: CoroutineDispatcher,
) : CuratedDeckRepository {

    override suspend fun saveUnlessInstalled(
        deck: CuratedDeck,
        cards: List<CreateFlashcardWithExamplesInput>,
    ): Unit = withContext(ioDispatcher) {
        val installedAt: Long = Instant.now().toEpochMilli()

        db.transaction {
            if (isInstalled(deck)) return@transaction

            db.insertDeck(
                deckId = deck.installedDeckId.value,
                name = deck.name,
                description = deck.description,
                tags = deck.tags,
                now = installedAt,
            )
            db.insertCardsWithExamples(
                cards = cards,
                json = json,
                firstCreatedAt = installedAt,
                coroutineContext = coroutineContext,
            )
        }
    }

    private fun isInstalled(deck: CuratedDeck): Boolean =
        db.deckQueries.findActiveById(deck.installedDeckId.value).executeAsOneOrNull() != null
}
