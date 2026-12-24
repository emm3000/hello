package com.emm.hello.newfeatures.capture

import androidx.annotation.StringRes
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester

@Composable
internal fun FocusFieldOnError(
    @StringRes errorRes: Int?,
    focusRequester: FocusRequester,
    bringIntoViewRequester: BringIntoViewRequester,
) {
    LaunchedEffect(errorRes) {
        if (errorRes == null) return@LaunchedEffect
        focusRequester.requestFocus()
        bringIntoViewRequester.bringIntoView()
    }
}
