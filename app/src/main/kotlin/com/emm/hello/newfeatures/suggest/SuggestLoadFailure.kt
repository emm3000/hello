package com.emm.hello.newfeatures.suggest

import java.time.Instant

sealed interface SuggestLoadFailure {

    data object Offline : SuggestLoadFailure
    data class CreditsExhausted(val resetAt: Instant?) : SuggestLoadFailure
    data object Technical : SuggestLoadFailure
}
