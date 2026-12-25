package com.emm.data.deck

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.emm.data.DeckQueries
import com.emm.data.HelloDb
import com.emm.data.localfirst.LocalFirstWrite
import com.emm.domain.deck.CreateDeckInput
import com.emm.domain.deck.Deck
import com.emm.domain.deck.DeckRepository
import com.emm.domain.deck.UpdateDeckInput
import com.emm.domain.ids.DeckId
import com.emm.domain.ids.toDeckId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.UUID

typealias DeckEntity = com.emm.data.Deck

@LocalFirstWrite
class DefaultDeckRepository(
    private val db: HelloDb,
    private val tagRepository: com.emm.domain.deck.TagRepository,
) : DeckRepository {

    private val dq: DeckQueries = db.deckQueries

    override suspend fun create(deck: CreateDeckInput) = withContext(Dispatchers.IO) {
        val now: Long = Instant.now().toEpochMilli()
        val newId: String = deck.id?.value ?: UUID.randomUUID().toString()

        db.transaction {
            dq.insert(
                id = newId,
                name = deck.name,
                description = deck.description,
                createdAt = now,
                updatedAt = now,
                deletedAt = null,
            )

            val tagIds: List<String> = deck.tags.map { tagName -> findOrCreateTagId(tagName, now) }
            linkTags(deckId = newId, tagIds = tagIds, now = now)
        }
        Unit
    }

    override suspend fun update(input: UpdateDeckInput): Unit = withContext(Dispatchers.IO) {
        require(input.name.isNotBlank()) { "Deck name must not be blank." }

        val now: Long = Instant.now().toEpochMilli()
        val deckId: String = input.deckId.value

        db.transaction {
            dq.findActiveById(deckId).executeAsOneOrNull()
                ?: throw NoSuchElementException("Deck not found or already deleted: $deckId")

            dq.update(
                name = input.name,
                description = input.description,
                updatedAt = now,
                id = deckId,
            )
            replaceTags(deckId = deckId, tagNames = input.tags, now = now)
        }
    }

    private fun replaceTags(deckId: String, tagNames: List<String>, now: Long) {
        val tagIds: List<String> = tagNames.map { tagName -> findOrCreateTagId(tagName, now) }
        // SQLDelight binds an empty IN() as an error; "__none__" never exists → deletes all.
        val keptTagIds: List<String> = tagIds.ifEmpty { listOf("__none__") }

        db.tagQueries.deleteDeckTagsExcept(deckId = deckId, keepTagIds = keptTagIds)
        linkTags(deckId = deckId, tagIds = tagIds, now = now)
    }

    private fun findOrCreateTagId(tagName: String, now: Long): String {
        val normalizedName: String = tagName.lowercase().trim()
        val existingTagId: String? = db.tagQueries.findByName(normalizedName).executeAsOneOrNull()?.id
        if (existingTagId != null) return existingTagId

        db.tagQueries.getOrCreateTags(name = normalizedName, createdAt = now)
        return db.tagQueries.findByName(normalizedName).executeAsOne().id
    }

    private fun linkTags(deckId: String, tagIds: List<String>, now: Long) {
        tagIds.forEach { tagId ->
            db.tagQueries.insertDeckTag(tagId = tagId, deckId = deckId, createdAt = now)
        }
    }

    override suspend fun softDeleteDeck(deckId: DeckId): Long = withContext(Dispatchers.IO) {
        val now: Long = Instant.now().toEpochMilli()

        db.transactionWithResult {
            dq.findActiveById(deckId.value).executeAsOneOrNull()
                ?: throw NoSuchElementException("Deck not found or already deleted: ${deckId.value}")

            // Cascade soft-delete (FK does not propagate deletedAt). Examples must go first:
            // softDeleteExamplesByDeck selects live flashcards, which stop matching once
            // softDeleteFlashcardsByDeck marks them deleted.
            dq.softDeleteExamplesByDeck(now = now, deckId = deckId.value)
            dq.softDeleteFlashcardsByDeck(now = now, deckId = deckId.value)
            dq.softDelete(now = now, id = deckId.value)

            now
        }
    }

    override suspend fun restoreDeck(deckId: DeckId, deletedAt: Long) = withContext(Dispatchers.IO) {
        db.transaction {
            // Restore only rows stamped with the exact cascade timestamp — rows deleted
            // earlier (different deletedAt) are intentionally left deleted.
            dq.restoreExamplesByDeck(deletedAt = deletedAt, deckId = deckId.value)
            dq.restoreFlashcardsByDeck(deckId = deckId.value, deletedAt = deletedAt)
            dq.restoreDeck(id = deckId.value, deletedAt = deletedAt)
        }
    }

    override fun fetchById(deckId: DeckId): Flow<Deck?> {
        val deckFlow = dq.findActiveById(deckId.value)
            .asFlow()
            .mapToOneOrNull(Dispatchers.IO)
            .map { entity -> entity?.toDomain() }
        val tagsFlow = tagRepository.fetchTagsForDeck(deckId)
        return combine(deckFlow, tagsFlow) { deck, tags ->
            deck?.copy(tags = tags)
        }
    }

    override fun fetchAll(): Flow<List<Deck>> {
        return dq
            .all()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { entities ->
                entities.map(DeckEntity::toDomain)
            }
    }

    override fun deckWithFlashcardCount(): Flow<List<Deck>> {
        return dq
            .deckWithFlashcardCount()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { counts ->
                counts.map { count ->
                    Deck(
                        id = count.id.toDeckId(),
                        name = count.name,
                        description = count.description.orEmpty(),
                        createdAt = count.createdAt.toLocalDateTime(),
                        cards = emptyList(),
                        cardsCount = count.flashcardCount,
                        tags = emptyList(),
                    )
                }
            }
    }
}
