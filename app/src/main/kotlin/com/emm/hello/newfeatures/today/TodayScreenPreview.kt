package com.emm.hello.newfeatures.today

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.emm.domain.study.DashboardStats
import com.emm.domain.study.NextDueBatch
import com.emm.hello.core.theme.HelloTheme
import java.time.Instant

@Preview(showBackground = true)
@Composable
private fun TodayScreenDuePreview() {
    HelloTheme {
        TodayScreen(
            state = TodayUiState(
                isLoading = false,
                stats = DashboardStats(
                    cardsStudiedToday = 0,
                    cardsDueToday = 8,
                    currentStreak = 5,
                    cardsDueThisWeek = 20,
                ),
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TodayScreenMidSessionPreview() {
    HelloTheme {
        TodayScreen(
            state = TodayUiState(
                isLoading = false,
                stats = DashboardStats(
                    cardsStudiedToday = 3,
                    cardsDueToday = 5,
                    currentStreak = 6,
                    cardsDueThisWeek = 12,
                ),
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TodayScreenNothingDuePreview() {
    HelloTheme {
        TodayScreen(
            state = TodayUiState(
                isLoading = false,
                stats = DashboardStats(
                    cardsStudiedToday = 8,
                    cardsDueToday = 0,
                    currentStreak = 6,
                    cardsDueThisWeek = 5,
                    nextDue = NextDueBatch(
                        at = Instant.now(),
                        cardCount = 3,
                        daysFromToday = 1,
                    ),
                ),
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TodayScreenCapReachedPreview() {
    HelloTheme {
        TodayScreen(
            state = TodayUiState(
                isLoading = false,
                stats = DashboardStats(
                    cardsStudiedToday = 10,
                    cardsDueToday = 0,
                    currentStreak = 6,
                    cardsDueThisWeek = 5,
                    heldBackNewCards = 25,
                ),
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TodayScreenLoadingPreview() {
    HelloTheme {
        TodayScreen(state = TodayUiState())
    }
}
