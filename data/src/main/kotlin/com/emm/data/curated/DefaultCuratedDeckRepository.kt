package com.emm.data.curated

import com.emm.data.HelloDb
import com.emm.data.deck.insertDeck
import com.emm.data.flashcard.insertCard
import com.emm.data.flashcard.replaceExamples
import com.emm.data.localfirst.LocalFirstWrite
import com.emm.domain.curated.CuratedCard
import com.emm.domain.curated.CuratedDeck
import com.emm.domain.curated.CuratedDeckRepository
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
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
        cards: List<CuratedCard>,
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
            cards.forEachIndexed { position, card ->
                // A blocking transaction does not notice cancellation; throwing here rolls the whole deck back.
                ensureActive()
                // The Library orders by createdAt, so a shared stamp would lose the catalog order.
                insertCardWithExamples(card = card, now = installedAt + position)
            }
        }
    }

    private fun isInstalled(deck: CuratedDeck): Boolean =
        db.deckQueries.findActiveById(deck.installedDeckId.value).executeAsOneOrNull() != null

    private fun insertCardWithExamples(card: CuratedCard, now: Long) {
        val cardId: String = card.flashcard.id?.value ?: UUID.randomUUID().toString()

        db.flashcardQueries.insertCard(cardId = cardId, input = card.flashcard, json = json, now = now)
        db.replaceExamples(examples = card.examples, flashcardId = cardId, now = now)
    }
}
