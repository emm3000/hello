package com.emm.hello.newfeatures.capture

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester

@Composable
internal fun FocusFieldOnError(
    rejectionCount: Int,
    focusRequester: FocusRequester,
    bringIntoViewRequester: BringIntoViewRequester,
) {
    val initialRejectionCount: Int = remember { rejectionCount }

    LaunchedEffect(rejectionCount) {
        if (rejectionCount == initialRejectionCount) return@LaunchedEffect
        focusRequester.requestFocus()
        bringIntoViewRequester.bringIntoView()
    }
}
