package com.emm.hello.newfeatures.shared

import androidx.annotation.StringRes
import com.emm.domain.generation.InputProblem
import com.emm.hello.R

@StringRes
fun InputProblem.messageRes(): Int = when (this) {
    InputProblem.EmptyInput -> R.string.capture_failure_empty_input
    InputProblem.Unintelligible -> R.string.capture_failure_unintelligible
    InputProblem.Contradictory -> R.string.capture_failure_contradictory
    InputProblem.Unmappable -> R.string.capture_failure_unmappable
}
