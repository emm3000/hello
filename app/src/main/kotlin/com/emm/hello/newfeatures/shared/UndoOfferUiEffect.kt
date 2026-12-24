package com.emm.hello.newfeatures.shared

import androidx.annotation.StringRes
import com.emm.hello.core.mvi.MviEffect

sealed interface UndoOfferUiEffect : MviEffect {
    data class ShowMessage(@StringRes val messageRes: Int) : UndoOfferUiEffect
}
