package com.emm.data.flashcard

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.emm.data.Flashcard
import com.emm.data.FlashcardExampleQueries
import com.emm.data.FlashcardQueries
import com.emm.data.FlashcardWithExamples
import com.emm.data.HelloDb
import com.emm.data.localfirst.LocalFirstWrite
import com.emm.domain.flashcard.CreateFlashcardInput
import com.emm.domain.flashcard.Example
import com.emm.domain.flashcard.FlashcardDetail
import com.emm.domain.flashcard.FlashcardRepository
import com.emm.domain.flashcard.UpdateFlashcardInput
import com.emm.domain.ids.FlashcardId
import com.emm.domain.ids.toFlashcardId
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

@LocalFirstWrite
class DefaultFlashcardRepository(
    private val db: HelloDb,
    private val json: Json,
    private val ioDispatcher: CoroutineDispatcher,
) : FlashcardRepository {

    private val dao: FlashcardQueries = db.flashcardQueries

    private val exampleDao: FlashcardExampleQueries = db.flashcardExampleQueries

    override suspend fun create(input: CreateFlashcardInput) = withContext(ioDispatcher) {
        val cardId: FlashcardId = input.id ?: UUID.randomUUID().toString().toFlashcardId()
        val now: Long = Instant.now().toEpochMilli()

        db.transaction {
            dao.insertCard(cardId = cardId.value, input = input, json = json, now = now)
        }
        return@withContext cardId
    }

    override suspend fun upsertExamples(
        examples: List<Example>,
        flashcardId: FlashcardId,
    ) = withContext(ioDispatcher) {
        val now: Long = Instant.now().toEpochMilli()

        db.transaction {
            dao.requireFlashcardNotDeleted(flashcardId.value)
            db.replaceExamples(examples = examples, flashcardId = flashcardId.value, now = now)
        }
    }

    override suspend fun update(input: UpdateFlashcardInput) = withContext(ioDispatcher) {
        require(!input.hasBlankWord) { "Flashcard word must not be blank." }

        val now: Long = Instant.now().toEpochMilli()
        val cardId: String = input.flashcardId.value

        db.transaction {
            dao.requireFlashcardNotDeleted(cardId)

            dao.updateChangedFields(
                word = input.word,
                meaning = input.meaning,
                translation = input.translation,
                phonetic = input.phonetic,
                partOfSpeech = input.partOfSpeech,
                updatedAt = now,
                id = cardId,
            )
            if (input.hasChangedExample) updateFirstExample(input = input, now = now)
            if (input.hasChangedTranslationOrMeaning && hasTranslationOrMeaning(cardId)) {
                dao.markEnriched(flashcardId = cardId, now = now)
            }
        }
    }

    override suspend fun softDeleteFlashcard(flashcardId: FlashcardId): Long = withContext(ioDispatcher) {
        val now: Long = Instant.now().toEpochMilli()

        db.transactionWithResult {
            dao.requireFlashcardNotDeleted(flashcardId.value)

            dao.softDelete(now = now, id = flashcardId.value)
            dao.softDeleteExamplesByFlashcard(now = now, flashcardId = flashcardId.value)

            now
        }
    }

    override suspend fun restoreFlashcard(flashcardId: FlashcardId, deletedAt: Long) = withContext(ioDispatcher) {
        db.transaction {
            // Restore only rows stamped with the exact cascade timestamp.
            dao.restoreExamplesByFlashcard(flashcardId = flashcardId.value, deletedAt = deletedAt)
            dao.restoreFlashcard(id = flashcardId.value, deletedAt = deletedAt)
        }
    }

    private fun updateFirstExample(input: UpdateFlashcardInput, now: Long) {
        val cardId: String = input.flashcardId.value
        val stored: Example? = dao.flashcardWithExamples(cardId).executeAsList().firstNotNullOfOrNull(::toExampleOrNull)
        val text: String = input.exampleText ?: stored?.text.orEmpty()
        val translation: String = input.exampleTranslation ?: stored?.translation.orEmpty()

        when {
            stored == null -> insertExample(cardId = cardId, text = text, translation = translation, now = now)
            text.isBlank() && translation.isBlank() -> exampleDao.softDelete(now = now, id = stored.exampleId)
            else -> exampleDao.updateText(
                text = text,
                translation = translation,
                updatedAt = now,
                id = stored.exampleId,
            )
        }
    }

    private fun insertExample(cardId: String, text: String, translation: String, now: Long) {
        if (text.isBlank() && translation.isBlank()) return

        exampleDao.insert(
            id = UUID.randomUUID().toString(),
            flashcardId = cardId,
            text = text,
            translation = translation,
            type = "",
            createdAt = now,
            updatedAt = now,
            deletedAt = null,
        )
    }

    private fun hasTranslationOrMeaning(cardId: String): Boolean {
        val card: Flashcard = dao.findById(cardId).executeAsOne()
        return !card.translation.isNullOrBlank() || card.meaning.isNotBlank()
    }

    override suspend fun fetchById(id: FlashcardId): FlashcardDetail = withContext(ioDispatcher) {
        val flashcardEntities: List<FlashcardWithExamples> = dao
            .flashcardWithExamples(id.value)
            .executeAsList()

        toDetailOrNull(flashcardEntities) ?: throw NoSuchElementException("Flashcard not found")
    }

    override fun observeById(id: FlashcardId): Flow<FlashcardDetail?> {
        return dao
            .flashcardWithExamples(id.value)
            .asFlow()
            .mapToList(ioDispatcher)
            .map(::toDetailOrNull)
    }

    private fun toDetailOrNull(flashcardEntities: List<FlashcardWithExamples>): FlashcardDetail? {
        val first: FlashcardWithExamples = flashcardEntities.firstOrNull() ?: return null

        val examples: List<Example> = flashcardEntities.mapNotNull(::toExampleOrNull)
        val review = mapFsrsCard(first)
        val flashcard = toDomainDetail(first, examples, json, review)
        return FlashcardDetail(
            flashcard = flashcard,
            studyCards = decodeStudyCards(first.studyCardsJson, json),
            qualityChecks = decodeQualityChecks(first.qualityChecksJson, json),
        )
    }
}
