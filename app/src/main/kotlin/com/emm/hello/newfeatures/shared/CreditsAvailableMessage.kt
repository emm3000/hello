package com.emm.hello.newfeatures.shared

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.emm.hello.R
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val creditsResetFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun creditsAvailableAfterMessage(resetAt: Instant): String {
    val availableAt: String = LocalDateTime
        .ofInstant(resetAt, ZoneId.systemDefault())
        .toLocalTime()
        .format(creditsResetFormatter)
    return stringResource(R.string.generation_credits_available_after, availableAt)
}
