package com.emm.data.deck

import com.emm.data.HelloDb

internal fun HelloDb.insertDeck(
    deckId: String,
    name: String,
    description: String,
    tags: List<String>,
    now: Long,
) {
    deckQueries.insert(
        id = deckId,
        name = name,
        description = description,
        createdAt = now,
        updatedAt = now,
        deletedAt = null,
    )

    val tagIds: List<String> = tags.map { tagName -> findOrCreateTagId(tagName, now) }
    linkTags(deckId = deckId, tagIds = tagIds, now = now)
}

internal fun HelloDb.findOrCreateTagId(tagName: String, now: Long): String {
    val normalizedName: String = tagName.lowercase().trim()
    val existingTagId: String? = tagQueries.findByName(normalizedName).executeAsOneOrNull()?.id
    if (existingTagId != null) return existingTagId

    tagQueries.getOrCreateTags(name = normalizedName, createdAt = now)
    return tagQueries.findByName(normalizedName).executeAsOne().id
}

internal fun HelloDb.linkTags(deckId: String, tagIds: List<String>, now: Long) {
    tagIds.forEach { tagId ->
        tagQueries.insertDeckTag(tagId = tagId, deckId = deckId, createdAt = now)
    }
}
