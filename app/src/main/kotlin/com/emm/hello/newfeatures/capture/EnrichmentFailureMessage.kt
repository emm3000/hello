package com.emm.hello.newfeatures.capture

import androidx.annotation.StringRes
import com.emm.domain.generation.EnrichmentFailureCause
import com.emm.hello.R
import com.emm.hello.newfeatures.shared.messageRes

@StringRes
fun EnrichmentFailureCause.captureReasonRes(): Int = when (this) {
    EnrichmentFailureCause.Technical -> R.string.capture_failure_technical
    EnrichmentFailureCause.AppCheckRejected -> R.string.capture_failure_app_check_rejected
    is EnrichmentFailureCause.WordProblem -> problem.messageRes()
    EnrichmentFailureCause.CreditsExhausted -> R.string.capture_failure_credits_exhausted
}
